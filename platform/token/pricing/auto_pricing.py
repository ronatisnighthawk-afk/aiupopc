"""Token 超市自动定价：官方价 × 折扣。服务器 cron 每天 04:00 跑一次（/etc/cron.d/aiupopc-pricing）。

流程
  1. 读 pricing-config.json：折扣、价格来源、各渠道要上架的模型（listing）。
  2. 抓官方价：百炼计费页（华北2 北京）、DeepSeek 官方价格页、火山方舟模型价格页（Seedance）。
     按输入长度分档（K=1000）和 DeepSeek 高峰/闲时分时都照官方规则写成 new-api 表达式计价；
     单档、不分时的写成倍率计价；图片按张（多种分辨率取最高价）。
     百炼按秒的视频、按万字符或按时长的语音，以及 Seedance，写成任务用量表达式（tiered_expr）。
  3. 和 Token 超市现有定价比，只改有变化的模型。同一计费单位下，最低档单价变化超过 max_change
     的先挂起，人工确认后加 --force 重跑；新模型直接写入。计费单位变了（例如按次占位价改成按秒）
     不按这个比例挂起，因为两个数不是同一单位。写入前备份到 /opt/backups/pricing/。
     正式写入分两次 PATCH：先 Token/图片/DeepSeek，再视频/语音/Seedance。
  4. listing 里已定好价的模型自动加进对应渠道（只加不删）。视频、语音、Seedance 默认不上架，
     除非 pricing-config.json 里 media.list_channels 为 true。
  门户「模型广场」每小时自动从 Token 超市同步，不用手动操作。
  每次运行结果写在 /opt/backups/pricing/LAST_RUN.json，日志 /opt/backups/pricing/auto-pricing.log。

用法（服务器 /opt/aiupopc-platform/pricing；仓库里是 platform/token/pricing）
  python3 auto_pricing.py             # 正式执行（会写价格；默认不 PUT 渠道上架视频/语音/Seedance）
  python3 auto_pricing.py --dry-run   # 只预览，不 PATCH 价格、不 PUT 渠道、不写备份
  python3 auto_pricing.py --force     # 连同挂起的大幅变价一起写入
  python3 auto_pricing.py --dry-run --force   # 仍只预览，--force 不会在预览时落库

预览时在日志里搜「媒体定价」：百炼视频（按秒）、百炼语音（按字符或时长）、Seedance（按输出 token）
各有多少个，以及每个有变化的模型的 billing 表达式。解析不到足够模型时整次退出，不改任何价格。
说明见 platform/token/docs/自动定价-视频与语音.md。
"""
import datetime
import json
import os
import re
import sys
import urllib.request
from html.parser import HTMLParser

import newapi_pricing as api

HERE = os.path.dirname(os.path.abspath(__file__))
BACKUP_DIR = "/opt/backups/pricing"
BAILIAN_URL = "https://help.aliyun.com/zh/model-studio/model-pricing"
DEEPSEEK_URL = "https://api-docs.deepseek.com/zh-cn/quick_start/pricing"
# 火山方舟模型价格（在线推理）。页面单元格里夹着零宽字符，解析前会去掉
SEEDANCE_URL = "https://www.volcengine.com/docs/82379/1544106"
MEDIA_KINDS = ("video", "voice_chars", "voice_seconds", "seedance")
FIELD_KEYS = ("seconds", "resolution", "audio", "characters", "tokens", "has_video")
TZ = "Asia/Shanghai"
# DeepSeek 闲时：周末全天，工作日 9 点前、12–14 点、18 点后。法定节假日官方算闲时，这里按工作日算，只会多收不会亏
OFF_PEAK = (f'(weekday("{TZ}") == 0 || weekday("{TZ}") == 6 || hour("{TZ}") < 9 || '
            f'(hour("{TZ}") >= 12 && hour("{TZ}") < 14) || hour("{TZ}") >= 18)')
NUM = r"(\d+(?:\.\d+)?)"


def log(msg):
    print(f"[{datetime.datetime.now():%Y-%m-%d %H:%M:%S}] {msg}", flush=True)


def fetch(url):
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 (aiupopc-pricing)"})
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.read().decode("utf-8", "replace")


# ---------- HTML 表格 ----------

class _Tables(HTMLParser):
    def __init__(self):
        super().__init__()
        self.tables, self.heading, self.in_h = [], "", False
        self.stack, self.cell, self.row = [], None, None

    def handle_starttag(self, tag, attrs):
        if tag in ("h1", "h2", "h3", "h4"):
            self.in_h, self.heading = True, ""
        elif tag == "table":
            self.stack.append({"heading": self.heading, "rows": []})
        elif tag == "tr" and self.stack:
            self.row = []
        elif tag in ("td", "th") and self.row is not None:
            span = dict(attrs).get("rowspan")
            self.cell = {"t": "", "rowspan": int(span) if span and span.isdigit() else 1}

    def handle_endtag(self, tag):
        if tag in ("h1", "h2", "h3", "h4"):
            self.in_h = False
        elif tag in ("td", "th") and self.cell is not None and self.row is not None:
            self.row.append(self.cell)
            self.cell = None
        elif tag == "tr" and self.row is not None and self.stack:
            self.stack[-1]["rows"].append(self.row)
            self.row = None
        elif tag == "table" and self.stack:
            self.tables.append(self.stack.pop())

    def handle_data(self, data):
        if self.in_h:
            self.heading += data
        if self.cell is not None:
            self.cell["t"] += data


def tables(html):
    """所有表格，rowspan 展开成完整的行"""
    p = _Tables()
    p.feed(html)
    out = []
    for t in p.tables:
        rows, carry = [], {}
        for r in t["rows"]:
            cells, i, col = [], 0, 0
            while i < len(r) or col in carry:
                if col in carry:
                    text, left = carry[col]
                    cells.append(text)
                    if left > 1:
                        carry[col] = (text, left - 1)
                    else:
                        del carry[col]
                else:
                    c = r[i]
                    i += 1
                    text = " ".join(c["t"].split())
                    cells.append(text)
                    if c["rowspan"] > 1:
                        carry[col] = (text, c["rowspan"] - 1)
                col += 1
            rows.append(cells)
        out.append({"heading": " ".join(t["heading"].split()), "rows": rows})
    return out


def price(cell):
    """'0.8元' / '原价2元（限时8折）'（取原价）/ '文本输入：0.5元' / '0.20元/张' -> float；
    '忙时 9元闲时 4.5元' -> (忙时, 闲时)；免费或看不懂 -> None"""
    s = cell.replace(" ", "")
    if "忙时" in s and "闲时" in s:
        peak, off = re.search("忙时" + NUM + "元", s), re.search("闲时" + NUM + "元", s)
        return (float(peak.group(1)), float(off.group(1))) if peak and off else None
    m = re.search("原价" + NUM + "元", s) or re.search(NUM + "元", s)
    return float(m.group(1)) if m else None


def tier_max(cell):
    """'0<Token≤32K' -> 32000，'256K<Token≤1M' -> 1000000；不是长度区间返回 None"""
    m = re.search(r"[≤<]=?(\d+(?:\.\d+)?)([KM])$", cell.replace(" ", ""))
    return int(float(m.group(1)) * (1000 if m.group(2) == "K" else 10 ** 6)) if m and "Token" in cell else None


def _merge(tiers, mx, vin, vout, cr):
    """同一档出现多行（思考 / 非思考模式）取较高价，保证不亏"""
    for t in tiers:
        if t["max"] == mx:
            t["in"], t["out"] = max(t["in"], vin), max(t["out"], vout)
            if cr is not None:
                t["cr"] = max(t["cr"] or 0, cr)
            return
    tiers.append({"max": mx, "in": vin, "out": vout, "cr": cr})


# ---------- 百炼 ----------

def bailian_prices(html, region):
    specs = {}
    for t in tables(html):
        rows = t["rows"]
        if t["heading"] != region or len(rows) < 2 or not rows[0] or "模型" not in rows[0][0]:
            continue
        col = {}
        for i, h in enumerate(rows[0]):
            if "Token数" in h or "Token范围" in h:
                col["len"] = i
            elif "缓存命中" in h:
                col["cr"] = i
            elif h.startswith("输入单价"):
                col.setdefault("in", i)
            elif h.startswith("输出单价"):
                col.setdefault("out", i)
        per_million = any("百万" in h for h in rows[0])
        for r in rows[1:]:
            model = r[0].split()[0] if r and r[0] else ""
            if not model or (model in specs and specs[model]["table"] != id(t)):
                continue  # 同一地域只认模型第一次出现的那张表
            cell = lambda k: r[col[k]] if k in col and col[k] < len(r) else ""
            if "元/张" in "".join(r):
                v = price(cell("out"))
                if isinstance(v, float):
                    s = specs.setdefault(model, {"kind": "image", "per": 0.0, "table": id(t)})
                    s["per"] = max(s["per"], v)
                continue
            if not per_million or "in" not in col:
                continue
            vin, vout = price(cell("in")), (price(cell("out")) if "out" in col else 0.0)
            if vin is None or vout is None:
                continue
            s = specs.setdefault(model, {"kind": "token", "tiers": [], "cache": "缓存" in r[0], "table": id(t)})
            mx, cr = tier_max(cell("len")), (price(cell("cr")) if "cr" in col else None)
            if isinstance(vin, tuple) or isinstance(vout, tuple):
                pin = vin if isinstance(vin, tuple) else (vin, vin)
                pout = vout if isinstance(vout, tuple) else (vout, vout)
                _merge(s["tiers"], mx, pin[1], pout[1], cr)
                _merge(s.setdefault("peak", []), mx, pin[0], pout[0], cr)
            else:
                _merge(s["tiers"], mx, vin, vout, cr)
    return specs


# ---------- DeepSeek ----------

def deepseek_prices(html):
    for t in tables(html):
        rows = t["rows"]
        if not rows or not rows[0] or rows[0][0] != "模型":
            continue
        names = [re.sub(r"\(\d+\)$", "", n).strip() for n in rows[0][1:]]
        val = {n: {} for n in names}
        for r in rows:
            if not r[0].startswith("价格") or len(r) < 3 + len(names):
                continue
            item = "cr" if "缓存命中" in r[1] else "in" if "缓存未命中" in r[1] else "out" if "输出" in r[1] else None
            when = "peak" if "高峰" in r[2] else "off" if "空闲" in r[2] else None
            for n, c in zip(names, r[3:]):
                v = price(c)
                if item and when and isinstance(v, float):
                    val[n][(item, when)] = v
        specs = {}
        for n, v in val.items():
            if all((k, w) in v for k in ("in", "out") for w in ("peak", "off")):
                tier = lambda w: [{"max": None, "in": v[("in", w)], "out": v[("out", w)], "cr": v.get(("cr", w))}]
                # DeepSeek 只有缓存命中价，没有缓存创建费（未命中就是普通输入价）
                specs[n] = {"kind": "token", "tiers": tier("off"), "peak": tier("peak"), "cache": True, "cc_rate": 1}
        return specs
    return {}


# ---------- 视频按秒 / 语音 / Seedance ----------

def _clean(text):
    return (text or "").replace("\u200b", "").replace("\ufeff", "").strip()


def _model_id(cell):
    token = _clean(cell).split()[0] if _clean(cell) else ""
    return token if re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9_./:+-]{0,127}", token) else ""


def _audio_flag(cell):
    raw, low = _clean(cell), _clean(cell).lower()
    if not raw:
        return None
    if "无声" in raw or "audio=false" in low:
        return False
    if "有声" in raw or "audio=true" in low:
        return True
    return None


def _in_beijing(table, region):
    """价目表按地域分节。标题就是配置的地域，或者是该地域下的产品小标题（不含其他地域字样）"""
    heading = _clean(table["heading"])
    if heading == region:
        return True
    other = ("新加坡", "美国", "德国", "日本", "香港", "国际", "全球", "弗吉尼亚", "法兰克福", "东京")
    if any(x in heading for x in other):
        return False
    blob = " ".join(_clean(c) for row in table["rows"][:2] for c in row)
    return not any(x in blob for x in other)


def _merge_tier(spec, resolution, audio, per):
    for tier in spec["tiers"]:
        if tier["resolution"] == resolution and tier["audio"] == audio:
            tier["per"] = max(tier["per"], per)
            return
    spec["tiers"].append({"resolution": resolution, "audio": audio, "per": per})


_RES_PAIR = re.compile(r"(\d+\s*[Pp]|4\s*[Kk])\s*[:：]\s*(\d+(?:\.\d+)?)\s*元\s*/\s*秒")


def bailian_media(html, region):
    """华北2 北京：按秒的视频，以及按万字符 / 按时长的语音。思考模式那种多行仍取较高价。"""
    video, voice = {}, {}
    for table in tables(html):
        if not _in_beijing(table, region):
            continue
        rows = table["rows"]
        if len(rows) < 2 or not rows[0] or "模型" not in _clean(rows[0][0]):
            continue
        heads = [_clean(h) for h in rows[0]]
        video_table = any("视频" in h or "分辨率" in h for h in heads)
        res_at = next((i for i, h in enumerate(heads) if "分辨率" in h), None)
        audio_at = next((i for i, h in enumerate(heads) if "视频类型" in h), None)
        if video_table:
            price_at = [i for i, h in enumerate(heads) if "单价" in h and "免费" not in h]
            for row in rows[1:]:
                model = _model_id(row[0] if row else "")
                if not model:
                    continue
                resolution = _clean(row[res_at]) if res_at is not None and res_at < len(row) else ""
                audio = _audio_flag(row[audio_at]) if audio_at is not None and audio_at < len(row) else None
                for index in price_at:
                    if index >= len(row):
                        continue
                    cell = _clean(row[index])
                    pairs = [(re.sub(r"\s+", "", name).upper(), float(val)) for name, val in _RES_PAIR.findall(cell)]
                    if pairs:
                        for name, val in pairs:
                            spec = video.setdefault(model, {"kind": "video", "tiers": []})
                            _merge_tier(spec, name, audio, val)
                        continue
                    compact = cell.replace(" ", "")
                    if "元/秒" not in compact and "每秒" not in heads[index]:
                        continue
                    val = price(cell)
                    if not isinstance(val, float):
                        continue
                    spec = video.setdefault(model, {"kind": "video", "tiers": []})
                    _merge_tier(spec, resolution or None, audio, val)
            continue
        char_at = [i for i, h in enumerate(heads) if "万字符" in h and "免费" not in h]
        sec_at = [i for i, h in enumerate(heads) if "单价" in h and "免费" not in h and "万字符" not in h]
        for row in rows[1:]:
            model = _model_id(row[0] if row else "")
            if not model or model in video:
                continue
            chars = []
            for index in char_at:
                if index < len(row):
                    val = price(_clean(row[index]))
                    if isinstance(val, float):
                        chars.append(val)
            if chars:
                spec = voice.setdefault(model, {"kind": "voice_chars", "per": max(chars)})
                if spec["kind"] == "voice_chars":
                    spec["per"] = max(spec["per"], max(chars))
                continue
            seconds = []
            for index in sec_at:
                if index >= len(row):
                    continue
                cell = _clean(row[index])
                compact = cell.replace(" ", "")
                if "百万" in compact or "元/张" in compact or "元/次" in compact:
                    continue
                if "元/秒" not in compact and "每秒" not in heads[index]:
                    continue
                val = price(cell)
                if isinstance(val, float):
                    seconds.append(val)
            if not seconds:
                continue
            spec = voice.setdefault(model, {"kind": "voice_seconds", "per": max(seconds)})
            if spec["kind"] == "voice_seconds":
                spec["per"] = max(spec["per"], max(seconds))
    video = {name: spec for name, spec in video.items() if spec.get("tiers")}
    return video, voice


_SEEDANCE_NAME = re.compile(r"(doubao-seedance-\d+(?:\.\d+)?(?:-[a-z0-9]+)*)")
_SEEDANCE_TIER = re.compile(r"分辨率为(.+?)输入不含视频：(\d+(?:\.\d+)?)输入包含视频：(\d+(?:\.\d+)?)")


def seedance_prices(html):
    """火山方舟在线推理：Seedance 按输出 token 的分辨率 / 是否含输入视频分档。元/秒示例表不拿来计价。"""
    specs = {}
    for table in tables(html):
        rows = table["rows"]
        if len(rows) < 2 or not rows[0] or "模型" not in _clean(rows[0][0]):
            continue
        heads = [_clean(h) for h in rows[0]]
        if not any("百万" in h for h in heads):
            continue
        price_at = next((i for i, h in enumerate(heads) if "在线" in h), 1)
        for row in rows[1:]:
            found = _SEEDANCE_NAME.search(re.sub(r"\s+", "", _clean(row[0] if row else "")))
            if not found or found.group(1) in specs or price_at >= len(row):
                continue
            compact = re.sub(r"\s+", "", _clean(row[price_at]))
            tiers = []
            for match in _SEEDANCE_TIER.finditer(compact):
                no_video, with_video = float(match.group(2)), float(match.group(3))
                for resolution in re.split(r"[，,、]", match.group(1)):
                    resolution = resolution.strip()
                    if not resolution:
                        continue
                    tiers.append({"resolution": resolution, "has_video": False, "per": no_video})
                    tiers.append({"resolution": resolution, "has_video": True, "per": with_video})
            if not tiers and re.fullmatch(r"\d+(?:\.\d+)?", compact):
                tiers.append({"resolution": None, "has_video": None, "per": float(compact)})
            if tiers:
                specs[found.group(1)] = {"kind": "seedance", "tiers": tiers}
    return specs


def expand_seedance(specs, cfg):
    """家族名保留，并按 seedance_models 展开到实际上架的模型 ID（同一份价格）"""
    mapping = cfg.get("seedance_models") or {}
    out = {}
    for name, spec in specs.items():
        names = [name]
        for alias in mapping.get(name) or []:
            if alias not in names:
                names.append(alias)
        for item in names:
            out.setdefault(item, spec)
    return out


def media_fields(cfg):
    fields = (cfg.get("media") or {}).get("fields") or {}
    bad = [key for key in FIELD_KEYS if not re.fullmatch(r"[A-Za-z_][A-Za-z0-9_]*", str(fields.get(key, "")))]
    if bad:
        sys.exit("pricing-config.json 的 media.fields 缺少合法字段名：" + "、".join(bad) + "。本次不改任何价格")
    return {key: fields[key] for key in FIELD_KEYS}


def _fmt(number):
    text = f"{number:.8f}".rstrip("0").rstrip(".")
    return text if text not in ("", "-0") else "0"


def _tier_call(name, body):
    safe = name.replace('"', "").replace("\\", "")[:40] or "档"
    return f'tier("{safe}", {body})'


def _chain_tiers(rows):
    """rows: (条件或 None, 档名, 表达式体)。最后一档无条件，未知分辨率按最高价收，避免少收"""
    if not rows:
        return ""
    parts = []
    for cond, name, body in rows[:-1]:
        parts.append(f"{cond} ? {_tier_call(name, body)} : ")
    _cond, name, body = rows[-1]
    parts.append(_tier_call(name, body))
    return "".join(parts)


def _priced_rows(tiers, cond_of, label_of, body_of):
    ordered = sorted(tiers, key=lambda item: (item["per"], label_of(item)))
    highest = ordered[-1]["per"]
    cheaper = [item for item in ordered if item["per"] < highest - 1e-12]
    top = [item for item in ordered if abs(item["per"] - highest) < 1e-12][-1]
    if not cheaper:
        labels = {label_of(item) for item in ordered}
        name = next(iter(labels)) if len(labels) == 1 else "最高档"
        return [(None, name, body_of(top))]
    if any(not cond_of(item) for item in cheaper):
        return [(None, "最高档", body_of(top))]
    rows = [(cond_of(item), label_of(item), body_of(item)) for item in cheaper]
    rows.append((None, label_of(top), body_of(top)))
    return rows


def build_media(spec, k, rate, fields):
    """任务用量表达式返回这一次请求的美元金额（rc.46 的 billingexpr：按秒、按字符不再除以 1e6；
    token 用量要自己 / 1000000）。字段名来自 media.fields，须与插件 usage schema 一致。"""
    usd = lambda cny: round(cny * k / rate, 8)
    kind = spec["kind"]
    if kind == "voice_chars":
        # 官方是元/万字符。系数保持「折扣后的美元/万字符」，再 /10000，避免按「美元/字符」四舍五入成 0。
        # 任务表达式的结果仍是这一次请求的美元。控制台可视化编辑器可能把它显示成原始表达式。
        expr = _tier_call("按字符", f'u("{fields["characters"]}") * {_fmt(usd(spec["per"]))} / 10000')
    elif kind == "voice_seconds":
        expr = _tier_call("按时长", f'u("{fields["seconds"]}") * {_fmt(usd(spec["per"]))}')
    elif kind == "video":
        # 整表都是同一种有声/无声时，不把 audio 写进条件：插件没报这个字段时不能把 720P 误判成最高档
        audios = {item.get("audio") for item in spec["tiers"]}
        use_audio = True in audios and False in audios
        use_res = len({item.get("resolution") for item in spec["tiers"] if item.get("resolution")}) > 1

        def cond(item):
            parts = []
            if use_res and item.get("resolution"):
                parts.append(f'u("{fields["resolution"]}") == "{item["resolution"]}"')
            if use_audio and item.get("audio") is True:
                parts.append(f'u("{fields["audio"]}") == true')
            elif use_audio and item.get("audio") is False:
                parts.append(f'u("{fields["audio"]}") == false')
            return " && ".join(parts)

        def label(item):
            bits = [item["resolution"]] if use_res and item.get("resolution") else []
            if use_audio and item.get("audio") is True:
                bits.append("有声")
            elif use_audio and item.get("audio") is False:
                bits.append("无声")
            return "-".join(bits) or "按秒"

        def body(item):
            return f'u("{fields["seconds"]}") * {_fmt(usd(item["per"]))}'

        expr = _chain_tiers(_priced_rows(spec["tiers"], cond, label, body))
    elif kind == "seedance":
        flags = {item.get("has_video") for item in spec["tiers"]}
        use_video = True in flags and False in flags
        use_res = len({item.get("resolution") for item in spec["tiers"] if item.get("resolution")}) > 1

        def cond(item):
            parts = []
            if use_res and item.get("resolution"):
                parts.append(f'u("{fields["resolution"]}") == "{item["resolution"]}"')
            if use_video and item.get("has_video") is True:
                parts.append(f'u("{fields["has_video"]}") == true')
            elif use_video and item.get("has_video") is False:
                parts.append(f'u("{fields["has_video"]}") == false')
            return " && ".join(parts)

        def label(item):
            if not use_res and not use_video:
                return "输出"
            bits = [item["resolution"]] if use_res and item.get("resolution") else []
            if use_video:
                bits.append("含视频" if item.get("has_video") else "不含视频")
            return "-".join(bits) or "输出"

        def body(item):
            return f'u("{fields["tokens"]}") * {_fmt(usd(item["per"]))} / 1000000'

        expr = _chain_tiers(_priced_rows(spec["tiers"], cond, label, body))
    else:
        return None
    return {"billing_setting.billing_mode": "tiered_expr", "billing_setting.billing_expr": expr}


def listing_add(models, have, priced, media_names, list_channels):
    """渠道上架名单。媒体模型默认不加，避免 dry-run 之外的正式跑也去改生产渠道。"""
    return [model for model in models
            if model not in have and model in priced and (list_channels or model not in media_names)]


def bill_unit(pricing, fields):
    """同一单位才比较涨跌幅度。按次占位价和按秒表达式不是同一单位。"""
    if not pricing:
        return ""
    if pricing.get("billing_setting.billing_mode") == "tiered_expr":
        expr = pricing.get("billing_setting.billing_expr") or ""
        if re.search(r"(?<![a-z_])p \*", expr):
            return "token"
        for key, unit in (("tokens", "seedance_tokens"), ("characters", "voice_chars"), ("seconds", "per_second")):
            if f'u("{fields[key]}")' in expr:
                return unit
        return "expr"
    if "ModelPrice" in pricing:
        return "call"
    if "ModelRatio" in pricing:
        return "token"
    return ""


# ---------- 生成 new-api 定价 ----------

def build(spec, k, rate):
    usd = lambda x: round(x * k / rate, 8)
    if spec["kind"] == "image":
        return {"billing_setting.billing_mode": "ratio", "ModelPrice": usd(spec["per"])}
    cache = spec.get("cache", False)
    crate, ccrate = (0.2, 1.25) if cache else (1, 1)  # 百炼缓存命中 10%~20%，按 20% 收；显式缓存创建 125%
    ccrate = spec.get("cc_rate", ccrate)
    tiers = sorted(spec["tiers"], key=lambda t: t["max"] or 10 ** 12)
    if len(tiers) == 1 and "peak" not in spec:
        t = tiers[0]
        return {"billing_setting.billing_mode": "ratio",
                "ModelRatio": round(t["in"] * k / rate / 2, 10),
                "CompletionRatio": round(t["out"] / t["in"], 6) if t["out"] else 1,
                "CacheRatio": round(t["cr"] / t["in"], 6) if t["cr"] is not None else crate,
                "CreateCacheRatio": ccrate}

    def chain(ts, prefix):
        ts = sorted(ts, key=lambda t: t["max"] or 10 ** 12)
        parts = []
        for i, t in enumerate(ts):
            lo = 0 if i == 0 else ts[i - 1]["max"]
            rng = "" if len(ts) == 1 else (f"{lo // 1000}K-{t['max'] // 1000}K" if t["max"] else f">{lo // 1000}K")
            cr = t["cr"] if t["cr"] is not None else t["in"] * crate
            cc = t["in"] * ccrate
            body = (f'tier("{prefix}{rng}" , p * {usd(t["in"]):g} + c * {usd(t["out"]):g} + cr * {usd(cr):g} + '
                    f'cc * {usd(cc):g} + cc1h * {usd(cc):g})').replace('" ,', '",')
            parts.append(body if i == len(ts) - 1 else f"len <= {t['max']} ? {body} : ")
        return "".join(parts) if len(parts) == 1 else f"({''.join(parts)})"

    if "peak" in spec:  # 闲时放前面：门户显示第一档，即“低至”价
        expr = f"{OFF_PEAK} ? {chain(tiers, '闲时')} : {chain(spec['peak'], '高峰')}"
    else:
        expr = chain(tiers, "").removeprefix("(").removesuffix(")") if len(tiers) > 1 else chain(tiers, "")
    return {"billing_setting.billing_mode": "tiered_expr", "billing_setting.billing_expr": expr}


def headline(pricing):
    """同一计费单位下的最低档单价，用来判断变价幅度。
    Token 表达式是美元/百万 Token；按秒、按字符、Seedance 的 u() 取表达式里第一档系数
    （Seedance 这一档是美元/百万输出 token）。"""
    if not pricing:
        return None
    if pricing.get("billing_setting.billing_mode") == "tiered_expr":
        expr = pricing.get("billing_setting.billing_expr", "")
        matched = re.search(r"(?<![a-z_])p \* ([0-9.eE+-]+)", expr) or re.search(
            r'u\("[^"]+"\) \* ([0-9.eE+-]+)', expr)
        return float(matched.group(1)) if matched else None
    if "ModelPrice" in pricing:
        return float(pricing["ModelPrice"])
    return float(pricing["ModelRatio"]) * 2 if "ModelRatio" in pricing else None


def same(a, b):
    if set(a) != set(b):
        return False
    for key, v in a.items():
        w = b[key]
        if isinstance(v, (int, float)) and isinstance(w, (int, float)):
            if abs(v - w) > max(abs(v), abs(w)) * 0.005:
                return False
        elif v != w:
            return False
    return True


# ---------- 主流程 ----------

def main():
    dry, force = "--dry-run" in sys.argv, "--force" in sys.argv
    cfg = json.load(open(os.path.join(HERE, "pricing-config.json"), encoding="utf-8"))
    fields = media_fields(cfg)  # 配置不合法就退出，此时还没有写库
    list_channels = bool((cfg.get("media") or {}).get("list_channels"))
    rate = float((api.call("GET", "/api/status") or {}).get("usd_exchange_rate") or 0)
    if rate <= 0:
        sys.exit("读不到 Token 超市汇率，本次不改任何价格")

    data = api.call("GET", "/api/channel/?p=1&page_size=100")
    channels = {c["id"]: c for c in (data.get("items", []) if isinstance(data, dict) else data)}
    source_of_type = {int(t): s for t, s in cfg["sources"].items()}

    try:
        bailian_html, deepseek_html, seedance_html = fetch(BAILIAN_URL), fetch(DEEPSEEK_URL), fetch(SEEDANCE_URL)
        official = {"bailian": bailian_prices(bailian_html, cfg["bailian_region"]),
                    "deepseek": deepseek_prices(deepseek_html)}
        video, voice = bailian_media(bailian_html, cfg["bailian_region"])
        seedance = seedance_prices(seedance_html)
    except Exception as e:
        sys.exit(f"抓取官方价失败，本次不改任何价格：{e}")
    for name, specs in official.items():
        if len(specs) < cfg["min_models"][name]:
            sys.exit(f"{name} 只解析到 {len(specs)} 个模型，页面结构可能变了，本次不改任何价格")
    media_counts = (("bailian_video", len(video), "百炼视频"),
                    ("bailian_voice", len(voice), "百炼语音"),
                    ("seedance", len(seedance), "Seedance"))
    for key, count, label in media_counts:
        need = cfg.get("min_models", {}).get(key)
        if not isinstance(need, int):
            sys.exit(f"pricing-config.json 的 min_models 缺少 {key}，本次不改任何价格")
        if count < need:
            sys.exit(f"{label} 只解析到 {count} 个模型（至少 {need}），页面结构可能变了，本次不改任何价格")
    token_names = set(official["bailian"]) | set(official["deepseek"])
    media = {}
    for group in (video, voice, expand_seedance(seedance, cfg)):
        for name, spec in group.items():
            if name not in token_names:
                media.setdefault(name, spec)
    log(f"官方价：百炼 Token/图片 {len(official['bailian'])} 个，DeepSeek {len(official['deepseek'])} 个，"
        f"百炼视频 {len(video)} 个，百炼语音 {len(voice)} 个，Seedance 家族 {len(seedance)} 个"
        f"（展开 {sum(1 for spec in media.values() if spec['kind'] == 'seedance')} 个模型名）；"
        f"汇率 {rate}；折扣 {cfg['discount']}；媒体渠道上架 {'开' if list_channels else '关'}")
    log("媒体表达式字段（须与 new-api 插件 usage schema 一致，否则正式写入会被拒绝）："
        + "，".join(f"{key}={fields[key]}" for key in FIELD_KEYS))

    # 要定价的模型 = 启用渠道里已有的模型 + listing 里要上架的，按渠道类型找价格来源
    wanted = {}
    for cid, c in channels.items():
        src = source_of_type.get(c["type"])
        if not src or c.get("status") != 1:
            continue
        names = {m for m in (c.get("models") or "").split(",") if m}
        names |= set(cfg.get("listing", {}).get(str(cid), []))
        for n in names:
            wanted.setdefault(n, set()).add(src)

    target, missing = {}, []
    for model, srcs in sorted(wanted.items()):
        if model in media:
            continue  # 视频、语音、Seedance 走下面的任务用量表达式，不记成「官方页没找到」
        k = cfg.get("model_discount", {}).get(model, cfg["discount"])
        built = [build(official[s][model], k, rate) for s in srcs if model in official[s]]
        if built:
            target[model] = max(built, key=lambda p: headline(p) or 0)  # 几个来源都有时按贵的定
        else:
            missing.append(model)
    for model, spec in sorted(media.items()):
        k = cfg.get("model_discount", {}).get(model, cfg["discount"])
        built = build_media(spec, k, rate, fields)
        if built:
            target[model] = built
    if missing:
        log(f"官方页上没找到、保持原价的模型：{', '.join(missing)}")

    current = api.current(list(target))
    now = {e["model_name"]: e.get("configured") or {} for e in current.get("entries", [])}
    changes, held = {}, {}
    for model, p in target.items():
        old = now.get(model) or {}
        if same(old, p):
            continue
        h_old, h_new = headline(old), headline(p)
        unit_old, unit_new = bill_unit(old, fields), bill_unit(p, fields)
        if (h_old and h_new and unit_old == unit_new and unit_old
                and abs(h_new - h_old) / h_old > cfg["max_change"] and not force):
            held[model] = f"{h_old * rate:.4g}→{h_new * rate:.4g} 元"
            continue
        changes[model] = p
    for model, p in changes.items():
        log(f"{'[预览] ' if dry else ''}{'新增' if not now.get(model) else '更新'} {model}："
            f"{json.dumps(p, ensure_ascii=False)[:400]}")
    if held:
        log(f"最低档单价变化超过 {cfg['max_change']:.0%}，已挂起（确认后加 --force 重跑）："
            + "；".join(f"{m}（{v}）" for m, v in held.items()))

    token_changes = {model: pricing for model, pricing in changes.items() if model not in media}
    media_changes = {model: pricing for model, pricing in changes.items() if model in media}
    if (token_changes or media_changes) and not dry:
        os.makedirs(BACKUP_DIR, exist_ok=True)
        path = f"{BACKUP_DIR}/auto-{datetime.datetime.now():%Y%m%d-%H%M%S}.json"
        json.dump(current, open(path, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
        if token_changes:
            api.patch(token_changes, current)
            log(f"已写入 Token/图片/DeepSeek {len(token_changes)} 个，原定价备份在 {path}")
        # 媒体表达式若和插件 usage schema 不一致，new-api 会拒绝这一次 PATCH。
        # Token 价已经落库；渠道上架在后面，且默认不含这些模型。
        if media_changes:
            api.patch(media_changes, current)
            log(f"已写入视频/语音/Seedance {len(media_changes)} 个，原定价备份在 {path}")

    # listing 里定好价、没有挂起的模型加进渠道（只加不删）
    priced = {m for m in target if m not in held} | {m for m, p in now.items() if p and m not in held}
    listed = []
    for cid, models in cfg.get("listing", {}).items():
        c = channels.get(int(cid))
        if not c:
            log(f"listing 里的渠道 {cid} 不存在，跳过")
            continue
        have = [m for m in (c.get("models") or "").split(",") if m]
        add = listing_add(models, have, priced, set(media), list_channels)
        if add:
            log(f"{'[预览] ' if dry else ''}渠道「{c['name']}」上架：{', '.join(add)}")
            if not dry:
                api.call("PUT", "/api/channel/", {"id": c["id"], "models": ",".join(have + add)})
            listed += add

    if not dry:
        os.makedirs(BACKUP_DIR, exist_ok=True)
        json.dump({"time": f"{datetime.datetime.now():%Y-%m-%d %H:%M:%S}", "changed": sorted(changes),
                   "listed": listed, "held": held, "missing": missing,
                   "media": {"video": len(video), "voice": len(voice), "seedance_families": len(seedance),
                             "list_channels": list_channels}},
                  open(f"{BACKUP_DIR}/LAST_RUN.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    log("完成" + ("（预览，未改动）" if dry else f"：改价 {len(changes)} 个，上架 {len(listed)} 个，挂起 {len(held)} 个"))


if __name__ == "__main__":
    main()

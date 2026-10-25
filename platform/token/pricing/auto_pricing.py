"""Token 超市自动定价：官方价 × 折扣。服务器 cron 每天 04:00 跑一次（/etc/cron.d/aiupopc-pricing）。

流程
  1. 读 pricing-config.json：折扣、价格来源、各渠道要上架的模型（listing）。
  2. 抓官方价：百炼计费页（华北2 北京）、DeepSeek 官方价格页。按输入长度分档（K=1000）和
     DeepSeek 高峰/闲时分时都照官方规则写成 new-api 表达式计价；单档、不分时的写成倍率计价；
     图片按张（多种分辨率取最高价）。视频、语音这类按秒/按字符的暂不处理。
  3. 和 Token 超市现有定价比，只改有变化的模型。最低档单价变化超过 max_change 的先挂起，
     人工确认后加 --force 重跑；新模型直接写入。写入前备份到 /opt/backups/pricing/。
  4. listing 里已定好价的模型自动加进对应渠道（只加不删）。
  门户「模型广场」每小时自动从 Token 超市同步，不用手动操作。
  每次运行结果写在 /opt/backups/pricing/LAST_RUN.json，日志 /opt/backups/pricing/auto-pricing.log。

用法（服务器 /opt/aiupopc-platform/pricing）
  python3 auto_pricing.py             # 正式执行
  python3 auto_pricing.py --dry-run   # 只看会改什么
  python3 auto_pricing.py --force     # 连同挂起的大幅变价一起写入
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
    """最低档输入单价（美元/百万 Token）或按次单价，用来判断变价幅度"""
    if not pricing:
        return None
    if "ModelPrice" in pricing:
        return float(pricing["ModelPrice"])
    if pricing.get("billing_setting.billing_mode") == "tiered_expr":
        m = re.search(r"(?<![a-z_])p \* ([0-9.eE+-]+)", pricing.get("billing_setting.billing_expr", ""))
        return float(m.group(1)) if m else None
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
    rate = float((api.call("GET", "/api/status") or {}).get("usd_exchange_rate") or 0)
    if rate <= 0:
        sys.exit("读不到 Token 超市汇率，本次不改任何价格")

    data = api.call("GET", "/api/channel/?p=1&page_size=100")
    channels = {c["id"]: c for c in (data.get("items", []) if isinstance(data, dict) else data)}
    source_of_type = {int(t): s for t, s in cfg["sources"].items()}

    try:
        official = {"bailian": bailian_prices(fetch(BAILIAN_URL), cfg["bailian_region"]),
                    "deepseek": deepseek_prices(fetch(DEEPSEEK_URL))}
    except Exception as e:
        sys.exit(f"抓取官方价失败，本次不改任何价格：{e}")
    for name, specs in official.items():
        if len(specs) < cfg["min_models"][name]:
            sys.exit(f"{name} 只解析到 {len(specs)} 个模型，页面结构可能变了，本次不改任何价格")
    log(f"官方价：百炼 {len(official['bailian'])} 个，DeepSeek {len(official['deepseek'])} 个；汇率 {rate}；"
        f"折扣 {cfg['discount']}")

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
        k = cfg.get("model_discount", {}).get(model, cfg["discount"])
        built = [build(official[s][model], k, rate) for s in srcs if model in official[s]]
        if built:
            target[model] = max(built, key=lambda p: headline(p) or 0)  # 几个来源都有时按贵的定
        else:
            missing.append(model)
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
        if h_old and h_new and abs(h_new - h_old) / h_old > cfg["max_change"] and not force:
            held[model] = f"{h_old * rate:.4g}→{h_new * rate:.4g} 元"
            continue
        changes[model] = p
    for model, p in changes.items():
        log(f"{'[预览] ' if dry else ''}{'新增' if not now.get(model) else '更新'} {model}："
            f"{json.dumps(p, ensure_ascii=False)[:400]}")
    if held:
        log(f"最低档单价变化超过 {cfg['max_change']:.0%}，已挂起（确认后加 --force 重跑）："
            + "；".join(f"{m}（{v}）" for m, v in held.items()))

    if changes and not dry:
        os.makedirs(BACKUP_DIR, exist_ok=True)
        path = f"{BACKUP_DIR}/auto-{datetime.datetime.now():%Y%m%d-%H%M%S}.json"
        json.dump(current, open(path, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
        api.patch(changes, current)
        log(f"已写入 {len(changes)} 个模型，原定价备份在 {path}")

    # listing 里定好价、没有挂起的模型加进渠道（只加不删）
    priced = {m for m in target if m not in held} | {m for m, p in now.items() if p and m not in held}
    listed = []
    for cid, models in cfg.get("listing", {}).items():
        c = channels.get(int(cid))
        if not c:
            log(f"listing 里的渠道 {cid} 不存在，跳过")
            continue
        have = [m for m in (c.get("models") or "").split(",") if m]
        add = [m for m in models if m not in have and m in priced]
        if add:
            log(f"{'[预览] ' if dry else ''}渠道「{c['name']}」上架：{', '.join(add)}")
            if not dry:
                api.call("PUT", "/api/channel/", {"id": c["id"], "models": ",".join(have + add)})
            listed += add

    if not dry:
        os.makedirs(BACKUP_DIR, exist_ok=True)
        json.dump({"time": f"{datetime.datetime.now():%Y-%m-%d %H:%M:%S}", "changed": sorted(changes),
                   "listed": listed, "held": held, "missing": missing},
                  open(f"{BACKUP_DIR}/LAST_RUN.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    log("完成" + ("（预览，未改动）" if dry else f"：改价 {len(changes)} 个，上架 {len(listed)} 个，挂起 {len(held)} 个"))


if __name__ == "__main__":
    main()

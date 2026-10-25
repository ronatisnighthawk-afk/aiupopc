"""One-off: price chosen Bailian models at DISCOUNT x official (Beijing region) from the saved pricing page.

usage: bailian_price.py tables.json out.json model [model ...]
Token models with one tier -> new-api ratio mode; several input-length tiers -> tiered_expr
(K = 1000, all tokens of a request billed at the tier of its total input, per the Bailian doc).
Cache: hit 20% of input (implicit cache; explicit is 10%), explicit cache creation 125%.
Images: per-image price, highest resolution price.
"""
import json
import re
import sys

RATE, K = 6.8, 0.8
REGION = "华北2（北京）"
NUM = r"(\d+(?:\.\d+)?)"


def price(cell):
    s = cell.replace(" ", "")
    m = re.search("原价" + NUM + "元", s) or re.search(NUM + "元", s)
    return float(m.group(1)) if m else None


def tier_max(cell):
    m = re.search(r"[≤<]=?(\d+(?:\.\d+)?)([KM])$", cell.replace(" ", ""))
    return int(float(m.group(1)) * (1000 if m.group(2) == "K" else 10 ** 6)) if m and "Token" in cell else None


def parse(tables, want):
    specs = {}
    for t in tables:
        if t["heading"] != REGION or len(t["rows"]) < 2 or "模型" not in t["rows"][0][0]:
            continue
        head = t["rows"][0]
        col = {}
        for i, h in enumerate(head):
            if "Token数" in h or "Token范围" in h:
                col["len"] = i
            elif "缓存命中" in h:
                col["cr"] = i
            elif h.startswith("输入单价"):
                col.setdefault("in", i)
            elif h.startswith("输出单价"):
                col.setdefault("out", i)
        for r in t["rows"][1:]:
            model = r[0].split()[0] if r and r[0] else ""
            if model not in want or (model in specs and specs[model]["table"] != id(t)):
                continue
            cell = lambda k: r[col[k]] if k in col and col[k] < len(r) else ""
            if "元/张" in "".join(r):
                v = price(cell("out"))
                s = specs.setdefault(model, {"kind": "image", "per": 0, "table": id(t)})
                s["per"] = max(s["per"], v or 0)
                continue
            vin, vout = price(cell("in")), (price(cell("out")) if "out" in col else 0.0)
            if vin is None or vout is None or "忙时" in cell("in"):
                continue
            s = specs.setdefault(model, {"kind": "token", "tiers": [], "cache": "缓存" in r[0], "table": id(t)})
            mx, cr = tier_max(cell("len")), (price(cell("cr")) if "cr" in col else None)
            for tier in s["tiers"]:
                if tier["max"] == mx:  # thinking / non-thinking rows: keep the higher price
                    tier["in"], tier["out"] = max(tier["in"], vin), max(tier["out"], vout)
                    break
            else:
                s["tiers"].append({"max": mx, "in": vin, "out": vout, "cr": cr})
    return specs


def usd(x):
    return round(x * K / RATE, 8)


def build(s):
    if s["kind"] == "image":
        return {"billing_setting.billing_mode": "ratio", "ModelPrice": usd(s["per"])}
    tiers = sorted(s["tiers"], key=lambda t: t["max"] or 10 ** 12)
    crate = 0.2 if s["cache"] else 1
    ccrate = 1.25 if s["cache"] else 1
    if len(tiers) == 1:
        t = tiers[0]
        return {"billing_setting.billing_mode": "ratio", "ModelRatio": round(t["in"] * K / RATE / 2, 10),
                "CompletionRatio": round(t["out"] / t["in"], 6) if t["out"] else 1,
                "CacheRatio": round(t["cr"] / t["in"], 6) if t["cr"] is not None else crate,
                "CreateCacheRatio": ccrate}
    parts = []
    for i, t in enumerate(tiers):
        lo = 0 if i == 0 else tiers[i - 1]["max"]
        label = f"{lo // 1000}K-{t['max'] // 1000}K" if t["max"] else f">{lo // 1000}K"
        cr = t["cr"] if t["cr"] is not None else t["in"] * crate
        cc = t["in"] * ccrate
        body = (f'tier("{label}", p * {usd(t["in"]):g} + c * {usd(t["out"]):g} + cr * {usd(cr):g} + '
                f'cc * {usd(cc):g} + cc1h * {usd(cc):g})')
        parts.append(body if i == len(tiers) - 1 else f"len <= {t['max']} ? {body} : ")
    return {"billing_setting.billing_mode": "tiered_expr", "billing_setting.billing_expr": "".join(parts)}


tables = json.load(open(sys.argv[1], encoding="utf-8"))
want = sys.argv[3:]
specs = parse(tables, set(want))
out = {}
for m in want:
    if m not in specs:
        print("NOT FOUND", m)
        continue
    s = specs[m]
    out[m] = build(s)
    if s["kind"] == "image":
        print(f"{m:24} 按张  官方 ¥{s['per']:g}/张 -> ¥{s['per'] * K:.4g}/张")
    else:
        tiers = " | ".join(f"≤{(t['max'] or 0) // 1000 or '∞'}K ¥{t['in']:g}/{t['out']:g}" for t in
                           sorted(s["tiers"], key=lambda t: t["max"] or 10 ** 12))
        print(f"{m:24} {out[m]['billing_setting.billing_mode']:11} 官方 {tiers}  缓存折扣={s['cache']}")
json.dump(out, open(sys.argv[2], "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print(len(out), "models ->", sys.argv[2])

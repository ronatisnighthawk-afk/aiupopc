"""Build new-api ratio-mode pricing at DISCOUNT x vendor official price.

new-api ratio mode: ModelRatio 1 = $2 per 1M input tokens; CompletionRatio, CacheRatio and
CreateCacheRatio are multiples of the input price. Official CNY prices are converted to
USD at OUR_RATE, the same rate api.aiupopc.cn uses to display CNY, so shown price =
official CNY x DISCOUNT exactly.

usage: price_build.py lmuai_prices.json out.json [discount]
"""
import json
import sys

OUR_RATE = 6.8
ALIASES = {"qwen3.8-max-0902": "qwen3.8-max"}  # our model name -> source model with the same price

src, out = sys.argv[1], sys.argv[2]
discount = float(sys.argv[3]) if len(sys.argv) > 3 else 0.8

rows = {r["model"]: r for r in json.load(open(src, encoding="utf-8"))}
for ours, theirs in ALIASES.items():
    rows[ours] = dict(rows[theirs], model=ours)

pricing, preview = {}, []
for name, r in rows.items():
    inp, outp = r["official_input_cny"], r["official_output_cny"]
    cr, cc = r["official_cache_read_cny"], r["official_cache_creation_cny"]
    if r["modality"] == "image" or not inp:
        continue
    pricing[name] = {
        "billing_setting.billing_mode": "ratio",
        "ModelRatio": round(inp * discount / OUR_RATE / 2, 10),
        "CompletionRatio": round(outp / inp, 6) if outp else 1,
        "CacheRatio": round(cr / inp, 6) if cr else 1,
        "CreateCacheRatio": round(cc / inp, 6) if cc else 1,
    }
    preview.append((name, inp * discount, outp * discount, cr * discount))

json.dump(pricing, open(out, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print(f"{len(pricing)} models at {discount:g} x official -> {out}")
for name, i, o, c in preview:
    print(f"  {name:28} 输入 ¥{i:.4g}/M  输出 ¥{o:.4g}/M  缓存读 ¥{c:.4g}/M")

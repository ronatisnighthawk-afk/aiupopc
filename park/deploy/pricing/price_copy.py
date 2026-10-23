"""Fetch lmuai public model prices and convert them to new-api tiered_expr coefficients.

lmuai /api/v1/public/models returns prices in USD per 1M tokens, converted from the
vendors' CNY list prices at fx_rate. We convert back to CNY with their fx_rate, then
to our USD unit with OUR display rate (usd_exchange_rate), so the CNY a user sees on
api.aiupopc.cn equals the CNY figure we intend.
"""
import json
import sys
import urllib.request

SRC = "https://api.lmuai.com/api/v1/public/models"
OURS = "https://api.aiupopc.cn/api/pricing"
OUR_RATE = 6.8  # api.aiupopc.cn usd_exchange_rate


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
    with urllib.request.urlopen(req, timeout=20) as r:
        return json.load(r)


def main(out_path):
    src = get(SRC)["data"]["models"]
    ours = {m["model_name"] for m in get(OURS)["data"]}
    rows = []
    for m in src:
        fx = m.get("fx_rate") or 6.688225
        row = {"model": m["model_id"], "provider": m["provider"], "name": m["name"],
               "modality": m.get("modality"), "aliases": m.get("aliases", []),
               "context": m.get("context_window"), "in_ours": m["model_id"] in ours}
        for basis in ("official", "min_effective"):
            for k in ("input", "output", "cache_read", "cache_creation"):
                usd = m.get(f"{basis}_{k}_per_1m") or 0
                cny = usd * fx
                row[f"{basis}_{k}_cny"] = round(cny, 4)
                row[f"{basis}_{k}_usd"] = round(cny / OUR_RATE, 6)
        rows.append(row)
    json.dump(rows, open(out_path, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print(f"{len(rows)} models -> {out_path}")
    print(f"{'model':28} {'ours':4} {'官方 入/出/缓存 ¥/M':24} {'对方售价 入/出/缓存 ¥/M':24}")
    for r in rows:
        o = f"{r['official_input_cny']:g}/{r['official_output_cny']:g}/{r['official_cache_read_cny']:g}"
        e = f"{r['min_effective_input_cny']:.3g}/{r['min_effective_output_cny']:.3g}/{r['min_effective_cache_read_cny']:.3g}"
        print(f"{r['model']:28} {'Y' if r['in_ours'] else '':4} {o:24} {e:24}")
    missing = sorted(ours - {r["model"] for r in rows} - {a for r in rows for a in r["aliases"]})
    print("ours but not in source:", missing)


if __name__ == "__main__":
    main(sys.argv[1])

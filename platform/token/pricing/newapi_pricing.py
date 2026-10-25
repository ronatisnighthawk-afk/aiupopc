"""Back up / apply per-model pricing on new-api via its admin API. Runs on the server.

usage:
  python3 newapi_pricing.py backup  pricing.json backup.json   # save current config of those models
  python3 newapi_pricing.py apply   pricing.json               # PATCH /api/option/model_pricing
  python3 newapi_pricing.py restore backup.json                # put the backed-up config back

Auth: NEWAPI_ADMIN_TOKEN from /opt/aiupopc-platform/secrets.env (system token of user 1). The token
is never printed.
"""
import json
import sys
import urllib.parse
import urllib.request

BASE = "https://api.aiupopc.cn"
SECRETS = "/opt/aiupopc-platform/secrets.env"


def token():
    for line in open(SECRETS, encoding="utf-8"):
        if line.startswith("NEWAPI_ADMIN_TOKEN="):
            return line.split("=", 1)[1].strip().strip('"').strip("'")
    sys.exit("NEWAPI_ADMIN_TOKEN missing in " + SECRETS)


def call(method, path, body=None):
    req = urllib.request.Request(BASE + path, method=method,
                                 data=None if body is None else json.dumps(body).encode(),
                                 headers={"Authorization": "Bearer " + token(), "New-Api-User": "1",
                                          "Content-Type": "application/json", "User-Agent": "aiupopc-pricing"})
    with urllib.request.urlopen(req, timeout=30) as r:
        d = json.load(r)
    if not d.get("success"):
        sys.exit(f"{method} {path} failed: {d.get('message')}")
    return d.get("data")


def current(models):
    q = urllib.parse.urlencode([("model", m) for m in models])
    return call("GET", "/api/option/model_pricing?" + q)


def patch(target, data):
    entries = {e["model_name"]: e for e in data.get("entries", [])}
    changes = [{"model_name": m,
                "expected_version": entries.get(m, {}).get("version") or data.get("empty_version"),
                "pricing": p}
               for m, p in target.items()]
    call("PATCH", "/api/option/model_pricing", {"changes": changes})
    return len(changes)


def main():
    cmd = sys.argv[1]
    if cmd == "backup":
        target = json.load(open(sys.argv[2], encoding="utf-8"))
        data = current(list(target))
        json.dump(data, open(sys.argv[3], "w", encoding="utf-8"), ensure_ascii=False, indent=1)
        configured = [e["model_name"] for e in data.get("entries", []) if e.get("configured")]
        print(f"backed up {len(target)} models ({len(configured)} had pricing) -> {sys.argv[3]}")
        print("had pricing:", configured)
    elif cmd == "apply":
        target = json.load(open(sys.argv[2], encoding="utf-8"))
        print("patched", patch(target, current(list(target))), "models")
    elif cmd == "channels":
        # channel overview without credentials
        data = call("GET", "/api/channel/?p=1&page_size=100")
        items = data.get("items", data) if isinstance(data, dict) else data
        for c in items:
            print(json.dumps({k: c.get(k) for k in ("id", "name", "type", "status", "base_url", "group",
                                                    "models", "model_mapping", "tag", "priority")},
                             ensure_ascii=False))
    elif cmd == "upstream":
        # model ids the upstream of a channel offers (GET /v1/models through the channel)
        data = call("GET", f"/api/channel/fetch_models/{sys.argv[2]}")
        names = sorted(data if isinstance(data, list) else data.get("models", []))
        print(len(names), "upstream models")
        print("\n".join(names))
    elif cmd == "test":
        # one tiny request through the channel: test <channel_id> <model>
        q = urllib.parse.urlencode({"model": sys.argv[3]})
        req = urllib.request.Request(f"{BASE}/api/channel/test/{sys.argv[2]}?{q}",
                                     headers={"Authorization": "Bearer " + token(), "New-Api-User": "1",
                                              "User-Agent": "aiupopc-pricing"})
        with urllib.request.urlopen(req, timeout=90) as r:
            d = json.load(r)
        print(sys.argv[3], "OK" if d.get("success") else "FAIL", d.get("time", ""), (d.get("message") or "")[:200])
    elif cmd == "set-channel":
        # set-channel <channel_id> '<json fields>'  e.g. '{"models": "a,b", "priority": 1}'
        call("PUT", "/api/channel/", {"id": int(sys.argv[2]), **json.loads(sys.argv[3])})
        print("channel", sys.argv[2], "updated")
    elif cmd == "restore":
        backup = json.load(open(sys.argv[2], encoding="utf-8"))
        target = {e["model_name"]: e.get("configured") or {} for e in backup.get("entries", [])}
        print("restored", patch(target, current(list(target))), "models")
    else:
        sys.exit(__doc__)


if __name__ == "__main__":
    main()

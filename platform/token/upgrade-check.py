#!/usr/bin/env python3
"""Token 超市（new-api）升级检查：管理令牌的各项权限、门户开户的整条流程。升级演练和正式升级后都跑这一份。

用法（在能访问 new-api 的容器里跑，演练时是隔离网络，正式环境是 edge 网络）：
  BASE=http://newapi:3000 ADMIN_TOKEN=<管理令牌> [LEGACY_TOKEN=<旧令牌>] [WRITES=1] python3 upgrade-check.py
  - ADMIN_TOKEN：要验证的管理令牌（rc.41 起是 nap_ 开头的具名令牌）。
  - LEGACY_TOKEN：可选，验证旧令牌在过渡期（升级后 30 天）内还能读。
  - WRITES=1：再验证渠道写入、渠道测试（只在演练的临时库里开；正式环境的渠道每天凌晨由自动定价改）。
测试开的用户名以 aiprh 开头，最后一行打印它的 ID。new-api rc.41 起删用户要网页二次验证，所以由调用方用 SQL 删除。
"""
import json
import os
import random
import string
import sys
import urllib.error
import urllib.request

BASE = os.environ.get("BASE", "http://newapi:3000").rstrip("/")
results = []


def call(method, path, token=None, uid=1, body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(BASE + path, data=data, method=method)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
        req.add_header("New-Api-User", str(uid))
    try:
        with urllib.request.urlopen(req, timeout=60) as resp:
            raw = resp.read()
            return resp.status, (json.loads(raw) if raw else {})
    except urllib.error.HTTPError as e:
        raw = e.read()
        try:
            return e.code, (json.loads(raw) if raw else {})
        except ValueError:
            return e.code, {"raw": raw[:200].decode(errors="replace")}


def check(name, ok, detail=""):
    results.append(ok)
    print(("✓ " if ok else "✗ ") + name + ("" if ok or not detail else "：" + detail))
    return ok


def ok(status, data):
    return status == 200 and data.get("success") is True


def brief(status, data):
    return "HTTP %s %s" % (status, json.dumps(data, ensure_ascii=False)[:160])


def admin_reads(label, token):
    for path, scope in (("/api/user/search?keyword=aip&p=1&page_size=1", "user:read"),
                        ("/api/log/?p=1&page_size=1&type=2", "log:read"),
                        ("/api/data/?start_timestamp=0&end_timestamp=1", "log:read"),
                        ("/api/channel/?p=1&page_size=1", "channel:read"),
                        ("/api/option/model_pricing", "option:read"),
                        ("/api/option/", "option:read")):
        st, d = call("GET", path, token)
        check("%s 读 %s %s" % (label, scope, path.split("?")[0]), ok(st, d), brief(st, d))


def option_write(token):
    """把一项现有配置原样写回，验证 option:write（不改任何值）"""
    st, d = call("GET", "/api/option/", token)
    items = d.get("data") or []
    item = next((o for o in items if o.get("key") == "SystemName"), None)
    if not check("找到 SystemName 配置", item is not None, brief(st, d)):
        return
    st, d = call("PUT", "/api/option/", token, body={"key": "SystemName", "value": item.get("value", "")})
    check("写 option:write（原值写回）", ok(st, d), brief(st, d))


def channel_writes(token):
    st, d = call("GET", "/api/channel/?p=1&page_size=1", token)
    rows = ((d.get("data") or {}).get("items")) or []
    if not check("取到一个渠道", bool(rows), brief(st, d)):
        return
    ch = rows[0]
    st, d = call("PUT", "/api/channel/", token, body={"id": ch["id"], "models": ch.get("models", "")})
    check("写 channel:write（模型列表原样写回）", ok(st, d), brief(st, d))
    st, d = call("GET", "/api/channel/test/%s" % ch["id"], token)
    denied = st in (401, 403) or "ACCESS_TOKEN" in json.dumps(d)
    check("操作 channel:operate（测试渠道，上游连不上也算通过）", not denied, brief(st, d))


def provision(token):
    """照门户开户的顺序走一遍：建用户 → 用户登录 → 建 API Key → 取 Key → 加减额度"""
    suffix = "".join(random.choices(string.ascii_lowercase + string.digits, k=8))
    username, password = "aiprh" + suffix, "Rh-" + "".join(random.choices(string.ascii_letters + string.digits, k=18))
    st, d = call("POST", "/api/user/", token, body={"username": username, "password": password, "display_name": "升级检查"})
    if not check("建普通用户（user:write，不需要二次验证）", ok(st, d), brief(st, d)):
        return None
    st, d = call("GET", "/api/user/search?keyword=%s&p=1&page_size=10" % username, token)
    items = (d.get("data") or {}).get("items") or []
    uid = next((u["id"] for u in items if u.get("username") == username), None)
    if not check("按用户名查到 ID", uid is not None, brief(st, d)):
        return None
    st, d = call("POST", "/api/user/login", body={"username": username, "password": password})
    access = (d.get("data") or {}).get("access_token") or ""
    check("用户登录拿到访问令牌", ok(st, d) and bool(access), brief(st, d))
    if access:
        st, d = call("POST", "/api/token/", access, uid, body={"name": "升级检查", "remain_quota": 0,
                                                              "unlimited_quota": True, "expired_time": -1})
        check("以用户身份建 API Key", ok(st, d), brief(st, d))
        st, d = call("GET", "/api/token/?p=1&page_size=100", access, uid)
        rows = (d.get("data") or {}).get("items") or []
        tid = next((t["id"] for t in rows if t.get("name") == "升级检查"), None)
        if check("列出 API Key", tid is not None, brief(st, d)):
            st, d = call("POST", "/api/token/%s/key" % tid, access, uid, body={})
            key = (d.get("data") or {}).get("key") or ""
            check("取出完整 Key", ok(st, d) and len(key) > 10, brief(st, d))
    for mode, want in (("add", 500000), ("subtract", 0)):
        st, d = call("POST", "/api/user/manage", token, body={"id": uid, "action": "add_quota", "mode": mode, "value": 500000})
        st2, u = call("GET", "/api/user/%s" % uid, token)
        quota = (u.get("data") or {}).get("quota")
        check("额度%s（发券、兑换、充值都靠它）" % ("增加" if mode == "add" else "扣回"), ok(st, d) and quota == want,
              "%s；余额 %s" % (brief(st, d), quota))
    st, d = call("PUT", "/api/user/", token, body={"id": uid, "username": username, "display_name": "升级检查", "password": password + "x"})
    print("· 管理员重设密码：%s（rc.41 起要网页二次验证，预期失败）" % ("成功" if ok(st, d) else "被拒"))
    return uid


def main():
    admin = os.environ.get("ADMIN_TOKEN", "")
    if not admin:
        sys.exit("缺 ADMIN_TOKEN")
    st, d = call("GET", "/api/status")
    data = d.get("data") or {}
    check("服务在线（%s，版本 %s）" % (data.get("system_name"), data.get("version")), ok(st, d), brief(st, d))
    legacy = os.environ.get("LEGACY_TOKEN", "")
    if legacy:
        admin_reads("旧令牌（过渡期）", legacy)
    admin_reads("管理令牌", admin)
    option_write(admin)
    if os.environ.get("WRITES") == "1":
        channel_writes(admin)
    uid = provision(admin)
    failed = results.count(False)
    print("结果：%d 项通过，%d 项失败" % (results.count(True), failed))
    print("TEST_USER_ID=%s" % (uid or ""))
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()

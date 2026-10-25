#!/usr/bin/env python3
"""统一认证端到端测试（在服务器上跑；各站点需处于短信测试模式）。

用法：python3 /opt/aiupopc-platform/auth-e2e.py
用临时手机号 13800000005：门户本地注册已关闭 → 在 AI 平台注册登录 → 平台签票据统一登录到园区版、校园版
（票据只能用一次、去向不对不能用、门户不能签门户票据）→ 三个站点是同一个 Token 账号 → 再次登录不重复建账号
→ AIGC 从 ai-studio 和 park-studio 进来是同一个用户。结束时删除各站点的测试账号、Token 账号和 AIGC 测试用户。
"""
import json
import secrets
import subprocess
import sys
import urllib.error
import urllib.parse
import urllib.request

from e2e_common import CLIENT_ID, Site, central_login, cleanup_phone, env_value, platform_ticket

PHONE = "13800000005"
PASSWORD = "Test@" + secrets.token_hex(4)
results = []


def check(name, ok, detail=""):
    results.append(ok)
    print("  %s %s%s" % ("✓" if ok else "✗", name, ("  (" + str(detail)[:150] + ")") if detail else ""))


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


def studio_me(studio_host, ticket):
    """用票据登录 AIGC（不跟随跳转，取会话 Cookie），再查 /api/me"""
    opener = urllib.request.build_opener(NoRedirect)
    url = "https://%s/auth/callback?%s" % (studio_host, urllib.parse.urlencode({"ticket": ticket, "next": "/"}))
    try:
        resp = opener.open(url, timeout=30)
        headers = resp.headers
    except urllib.error.HTTPError as e:
        headers = e.headers
    cookie = next((c.split(";", 1)[0] for c in headers.get_all("Set-Cookie") or [] if c.startswith("aiup_studio=")), "")
    if not cookie:
        return {}
    req = urllib.request.Request("https://%s/api/me" % studio_host, headers={"Cookie": cookie})
    with urllib.request.urlopen(req, timeout=30) as resp:
        return json.loads(resp.read().decode())


def studio_delete_user(uid):
    subprocess.run(["docker", "compose", "exec", "-T", "studio", "python", "-c",
                    "import sqlite3; c = sqlite3.connect('/app/data/studio.db'); "
                    "c.execute('DELETE FROM users WHERE id = ?', (%r,)); c.commit()" % uid],
                   cwd="/opt/aiupopc-platform/aigc", capture_output=True, stdin=subprocess.DEVNULL)


ai, park, edu = Site("ai"), Site("park"), Site("edu")
studio_hosts = {name: env_value(site.base_dir + "/config.env", "AIGC_HOST")
                for name, site in (("ai", ai), ("park", park), ("edu", edu))}
print("== 统一认证：账号中心 %s，门户 %s、%s" % (ai.host, park.host, edu.host))
cleanup_phone(PHONE)
studio_uid = None
try:
    print("== 门户本地注册已关闭")
    park.clear_limits()
    res = park.api("POST", "/auth/sms/send", {"phone": PHONE, "uuid": "x", "code": "x"})
    check("园区版不再发验证码", res.get("code") != 200 and "AI 平台" in (res.get("msg") or ""), res.get("msg"))
    edu.clear_limits()
    res = edu.api("POST", "/auth/phone/register", {"phone": PHONE, "smsCode": "000000", "password": PASSWORD}, encrypt=True)
    check("校园版不再本地注册", res.get("code") != 200 and "AI 平台" in (res.get("msg") or ""), res.get("msg"))

    print("== 在 AI 平台注册登录")
    reg, ai_token = ai.register_and_login(PHONE, PASSWORD)
    check("平台注册", reg.get("code") == 200, reg.get("msg"))
    check("平台登录", bool(ai_token))

    print("== 统一登录到两个门户")
    tokens = {"ai": ai_token}
    for site in (park, edu):
        ticket = platform_ticket(ai, ai_token, site.name)
        check("[%s] 平台签发票据" % site.name, bool(ticket))
        res = site.api("POST", "/auth/platform/login", {"ticket": ticket, "clientId": CLIENT_ID})
        token = (res.get("data") or {}).get("access_token")
        check("[%s] 统一登录" % site.name, bool(token), res.get("msg"))
        site.clear_limits()
        again = site.api("POST", "/auth/platform/login", {"ticket": ticket, "clientId": CLIENT_ID})
        check("[%s] 同一张票据不能再用" % site.name, again.get("code") != 200, again.get("msg"))
        info = (site.api("GET", "/system/user/getInfo", token=token).get("data") or {}).get("user") or {}
        check("[%s] 本地账号用的是这个手机号" % site.name, info.get("userName") == PHONE, info.get("userName"))
        link = site.sql("select count(*) from portal_account_link l join sys_user u on u.user_id = l.user_id "
                        "where u.user_name = '%s'" % PHONE)
        check("[%s] 记下了与平台账号的关联" % site.name, link == "1", link)
        tokens[site.name] = token

    ticket = platform_ticket(ai, ai_token, "park")
    edu.clear_limits()
    res = edu.api("POST", "/auth/platform/login", {"ticket": ticket, "clientId": CLIENT_ID})
    check("签给园区版的票据不能登录校园版", res.get("code") != 200, res.get("msg"))
    res = park.api("POST", "/portal/user/sso/ticket", token=tokens["park"], params={"target": "edu"})
    check("门户不能签发去往其他站点的票据", res.get("code") != 200, res.get("msg"))
    res = ai.api("POST", "/portal/user/sso/ticket", params={"target": "park"})
    check("没登录平台不能签票据", res.get("code") != 200, res.get("msg"))

    print("== 余额是同一份")
    names = {}
    for name, site in (("ai", ai), ("park", park), ("edu", edu)):
        names[name] = (site.api("GET", "/portal/user/token", token=tokens[name]).get("data") or {}).get("username")
    check("三个站点是同一个 Token 账号（平台开的 aip 账号）",
          len(set(names.values())) == 1 and str(names["ai"]).startswith("aip"), names)

    print("== 再次统一登录")
    res, token2 = central_login(ai, ai_token, park)
    users = park.sql("select count(*) from sys_user where user_name = '%s' or phone_number = '%s'" % (PHONE, PHONE))
    check("关联到同一个本地账号，不重复建", bool(token2) and users == "1", users)

    print("== AIGC 三个入口认同一个账号")
    t_ai = (ai.api("POST", "/portal/user/sso/ticket", token=ai_token).get("data") or {}).get("ticket")
    me_ai = studio_me(studio_hosts["ai"], t_ai)
    t_park = (park.api("POST", "/portal/user/sso/ticket", token=tokens["park"]).get("data") or {}).get("ticket")
    me_park = studio_me(studio_hosts["park"], t_park)
    studio_uid = me_ai.get("id")
    check("从 ai-studio 进来是统一用户", str(studio_uid or "").startswith("u:"), studio_uid)
    check("从 park-studio 进来是同一个用户", me_park.get("id") == studio_uid, me_park.get("id"))
    check("各入口显示自己的版本", me_ai.get("edition") == "ai" and me_park.get("edition") == "park",
          (me_ai.get("edition"), me_park.get("edition")))
finally:
    if studio_uid:
        studio_delete_user(studio_uid)
    cleanup_phone(PHONE)
    left = sum(int(Site(n).sql("select count(*) from sys_user where user_name = '%s'" % PHONE) or 0) for n in ("ai", "park", "edu"))
    print("== 清理测试数据：%s" % ("完成" if left == 0 else "还剩 %d 条，请检查" % left))

passed = sum(1 for r in results if r)
print("== 结果 %d/%d 通过" % (passed, len(results)))
sys.exit(0 if passed == len(results) else 1)

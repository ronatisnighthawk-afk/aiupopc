#!/usr/bin/env python3
"""模型聚合平台（new-api，api.aiupopc.cn）用 AIupOPC 账号一键登录的端到端测试（在服务器上跑；平台需处于短信测试模式）。

用法：python3 /opt/aiupopc-platform/oidc-e2e.py
流程与浏览器一致：向 new-api 要 state → 在 AI 平台注册登录 → 平台授权接口签发授权码 → new-api 回调接口
GET /api/oauth/oidc?code&state（new-api 在内网向平台换令牌、查用户信息）→ 用拿到的会话查 /api/user/self，
登录的必须是这个平台用户自己的 aip 账号（与平台库 portal_newapi_account.newapi_user_id 一致，同一份余额）。
另外覆盖：new-api 的 OIDC 开关与显示名、未登录不能授权、应用和回调地址白名单、授权码只能用一次、
客户端密钥错误被拒、再次登录仍是同一个账号、账号绑定写在 new-api 的 users.oidc_id 上。
用临时手机号 13800000007，结束时删除测试账号与自动开通的 aip 账号。
"""
import subprocess
import sys
import urllib.parse

import requests

import e2e_common
from e2e_common import Site

PHONE = "13800000007"
CLIENT_ID = "token-market"
API_HOST = e2e_common.env_value("/opt/aiupopc-platform/config.env", "API_HOST")
API = "https://" + API_HOST
REDIRECT = API + "/oauth/oidc"
UA = {"User-Agent": "oidc-e2e"}

results = []


def check(name, ok, detail=""):
    results.append(ok)
    print("  %s %s%s" % ("✓" if ok else "✗", name, ("  (" + str(detail)[:160] + ")") if detail else ""))


def new_state():
    res = requests.post(API + "/api/oauth/state", json={"provider": "oidc", "intent": "login"}, headers=UA, timeout=20)
    body = res.json()
    return (body.get("data") or {}).get("flow_token"), body


def authorize(ai, token, state, client_id=CLIENT_ID, redirect=REDIRECT):
    return ai.api("POST", "/portal/user/oidc/authorize", {"clientId": client_id, "redirectUri": redirect, "state": state,
                                                          "scope": "openid profile email"}, token=token)


def callback(session, redirect_url):
    """浏览器跳回 new-api 的 /oauth/oidc 后，前端调 GET /api/oauth/oidc?code&state"""
    query = urllib.parse.urlparse(redirect_url).query
    return session.get(API + "/api/oauth/oidc?" + query, headers=UA, timeout=30)


def newapi_sql(statement):
    return subprocess.run(["docker", "compose", "exec", "-T", "postgres", "psql", "-U", "newapi", "-d", "new-api", "-At", "-c", statement],
                          cwd="/opt/aiupopc-platform/newapi", capture_output=True, text=True, stdin=subprocess.DEVNULL).stdout.strip()


def token_endpoint_status(form):
    """在 new-api 容器里直连平台的令牌接口（与 new-api 换令牌时的路径相同），返回 HTTP 状态码"""
    data = urllib.parse.urlencode(form)
    out = subprocess.run(["docker", "exec", "newapi-new-api-1", "sh", "-c",
                          "wget -S -qO- --post-data '%s' --header 'Content-Type: application/x-www-form-urlencoded' "
                          "http://platform-server:8080/portal/oidc/token 2>&1 | grep -m1 'HTTP/'" % data],
                         capture_output=True, text=True, stdin=subprocess.DEVNULL).stdout.strip()
    return out


def login_once(ai, token):
    state, _ = new_state()
    res = authorize(ai, token, state)
    redirect = (res.get("data") or {}).get("redirect", "")
    session = requests.Session()
    resp = callback(session, redirect) if redirect else None
    body = resp.json() if resp is not None else {}
    return state, redirect, session, body


def main():
    ai = Site("ai")
    print("— new-api 的 OIDC 设置")
    status = requests.get(API + "/api/status", headers=UA, timeout=20).json().get("data") or {}
    check("OIDC 登录已开启", status.get("oidc_enabled") is True, status.get("oidc_enabled"))
    check("授权页是 AI 平台", status.get("oidc_authorization_endpoint") == "https://%s/oauth/authorize" % ai.host,
          status.get("oidc_authorization_endpoint"))
    check("客户端标识 token-market", status.get("oidc_client_id") == CLIENT_ID, status.get("oidc_client_id"))
    flags = newapi_sql("select string_agg(key || '=' || value, ',' order by key) from options "
                       "where key in ('RegisterEnabled', 'PasswordRegisterEnabled', 'PasswordLoginEnabled')")
    check("注册仍关闭（不会因登录自动建号）、密码登录没被关掉",
          "PasswordRegisterEnabled=false" in flags and "RegisterEnabled=false" in flags and "PasswordLoginEnabled=false" not in flags, flags)

    state, body = new_state()
    check("new-api 发 state", bool(state), body.get("message"))
    res = authorize(ai, None, state)
    check("没登录平台不能授权", res.get("code") != 200, res.get("code"))

    reg, token = e2e_common.test_user(ai, PHONE)
    check("平台注册登录", bool(token), reg.get("msg"))
    if not token:
        return
    uid = ai.user_id(PHONE)

    res = authorize(ai, token, state, client_id="someone-else")
    check("未知应用被拒", res.get("code") != 200, res.get("msg"))
    res = authorize(ai, token, state, redirect="https://evil.example.com/oauth/oidc")
    check("回调地址不在白名单被拒", res.get("code") != 200, res.get("msg"))

    print("— 一键登录")
    res = authorize(ai, token, state)
    redirect = (res.get("data") or {}).get("redirect", "")
    query = dict(urllib.parse.parse_qsl(urllib.parse.urlparse(redirect).query))
    check("平台签发授权码并跳回 new-api", redirect.startswith(REDIRECT + "?") and query.get("state") == state and bool(query.get("code")),
          redirect[:80])
    newapi_id = ai.sql("select newapi_user_id from portal_newapi_account where user_id = %s" % uid)
    check("授权前已开通 aip 账号", newapi_id.isdigit(), newapi_id)
    bound = newapi_sql("select oidc_id from users where id = %s" % (newapi_id or 0))
    check("new-api 账号绑定了平台用户（users.oidc_id）", bound == uid, bound)

    session = requests.Session()
    resp = callback(session, redirect)
    body = resp.json()
    data = body.get("data") or {}
    login_id = str((data.get("user") or {}).get("id", ""))
    check("new-api 回调登录成功", body.get("success") is True and bool(data.get("access_token")), body.get("message"))
    check("签发了会话（刷新 cookie）", len(session.cookies) > 0, ",".join(c.name for c in session.cookies))
    check("登录的是这个用户的 aip 账号", login_id == newapi_id, "%s / %s" % (login_id, newapi_id))
    # rc.37 的会话：访问令牌放 Authorization，New-Api-User 必须与登录用户一致
    self_res = session.get(API + "/api/user/self", headers={**UA, "New-Api-User": login_id,
                                                             "Authorization": "Bearer " + str(data.get("access_token", ""))},
                           timeout=20).json()
    self_id = str((self_res.get("data") or {}).get("id", ""))
    check("用这个会话查 /api/user/self 是同一个账号", self_res.get("success") is True and self_id == newapi_id,
          self_res.get("message") or self_id)
    check("账号名是 aip 前缀", str((self_res.get("data") or {}).get("username", "")).startswith("aip"),
          (self_res.get("data") or {}).get("username"))

    again = callback(requests.Session(), redirect).json()
    check("同一个授权码和 state 不能再用", again.get("success") is not True, again.get("message"))

    print("— 令牌接口")
    status_line = token_endpoint_status({"grant_type": "authorization_code", "code": query.get("code", ""),
                                         "client_id": CLIENT_ID, "client_secret": "wrong", "redirect_uri": REDIRECT})
    check("客户端密钥错误被拒（401）", "401" in status_line, status_line)
    status_line = token_endpoint_status({"grant_type": "authorization_code", "code": "0" * 64,
                                         "client_id": CLIENT_ID, "client_secret": e2e_common.env_value(
                                             "/opt/aiupopc-platform/secrets.env", "NEWAPI_OIDC_CLIENT_SECRET"),
                                         "redirect_uri": REDIRECT})
    check("无效授权码被拒（400）", "400" in status_line, status_line)

    print("— 再次登录")
    _, _, session2, body2 = login_once(ai, token)
    check("再次一键登录仍是同一个账号", str(((body2.get("data") or {}).get("user") or {}).get("id", "")) == newapi_id,
          body2.get("message"))
    users = newapi_sql("select count(*) from users where oidc_id = '%s' and deleted_at is null" % uid)
    check("没有多建账号", users == "1", users)


if __name__ == "__main__":
    try:
        main()
    finally:
        e2e_common.cleanup_phone(PHONE, sites=("ai",))
    print("\n%d/%d 通过" % (sum(results), len(results)))
    sys.exit(0 if all(results) else 1)

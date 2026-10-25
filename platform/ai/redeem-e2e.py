#!/usr/bin/env python3
"""兑换码充值端到端测试（在服务器上跑；门户需处于短信测试模式）。

用法：python3 /opt/aiupopc-platform/redeem-e2e.py ai|park|edu [访问域名]
ai 为公共 AI 平台；park / edu 走各自门户，兑换码统一在公共 AI 平台核销（测试兑换码在平台库里准备和核对）。
用临时手机号 13800000004 注册，造几张测试兑换码（面值 0.01 元），覆盖：兑换成功并到账、重复兑换、作废、过期、
格式错误、不存在、大小写与短横线容错、兑换记录不含批次信息、后台接口权限。
结束时删除测试兑换码、测试账号，以及兑换时自动开通的 Token 平台账号。
"""
import base64
import json
import secrets
import subprocess
import sys
import urllib.error
import urllib.request

from cryptography.hazmat.primitives import padding, serialization
from cryptography.hazmat.primitives.asymmetric import padding as rsa_padding
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes

# 门户版本：ai 是公共 AI 平台自己；park / edu 的 AI 办公数据（产品、渠道、线索、兑换码）都在平台库里，账号在各自的库里
EDITIONS = {
    "ai": ("/opt/aiupopc-platform", "platform-redis", "platform-mysql"),
    "park": ("/opt/aiupopc", "redis", "mysql"),
    "edu": ("/opt/aiupopc-campus", "campus-redis", "campus-mysql"),
}
EDITION = sys.argv[1] if len(sys.argv) > 1 else "ai"
if EDITION not in EDITIONS:
    raise SystemExit("用法：%s ai|park|edu [访问域名]" % sys.argv[0])
BASE_DIR, REDIS, MYSQL = EDITIONS[EDITION]
COMPOSE_DIR = BASE_DIR + "/ruoyi"
PLATFORM_DIR = "/opt/aiupopc-platform/ruoyi"
CLIENT_ID = "e5cd7e4891bf95d1d19206ce24a7b32e"
PHONE = "13800000004"
PASSWORD = "Test@" + secrets.token_hex(4)
BATCH = "E2E-REDEEM"
CODES = {  # 名称: (兑换码, 状态, 截止时间SQL)
    "ok": ("E2EA-AAAA-AAAA-AAAA", "0", "null"),
    "ok2": ("E2EB-BBBB-BBBB-BBBB", "0", "null"),
    "void": ("E2EC-CCCC-CCCC-CCCC", "2", "null"),
    "expired": ("E2ED-DDDD-DDDD-DDDD", "0", "date_sub(now(), interval 1 day)"),
}


def env_value(path, key):
    with open(path, encoding="utf-8") as f:
        for line in f:
            if line.startswith(key + "="):
                return line.split("=", 1)[1].strip().strip('"').strip("'")
    raise SystemExit("%s 里没有 %s" % (path, key))


HOST = sys.argv[2] if len(sys.argv) > 2 else env_value(BASE_DIR + "/config.env", "PORTAL_HOST")
API = "https://%s/prod-api" % HOST
PUBLIC_KEY = serialization.load_der_public_key(base64.b64decode(env_value(BASE_DIR + "/secrets.env", "API_REQUEST_PUBLIC_KEY")))
NEWAPI = "https://" + env_value("/opt/aiupopc-platform/config.env", "API_HOST")
NEWAPI_TOKEN = env_value("/opt/aiupopc-platform/secrets.env", "NEWAPI_ADMIN_TOKEN")

results = []


def check(name, ok, detail=""):
    results.append(ok)
    print("  %s %s%s" % ("✓" if ok else "✗", name, ("  (" + str(detail)[:140] + ")") if detail else ""))


def compose_exec(service, cmd, cwd=COMPOSE_DIR):
    return subprocess.run(["docker", "compose", "exec", "-T", service, "sh", "-c", cmd], cwd=cwd,
                          capture_output=True, text=True, stdin=subprocess.DEVNULL).stdout.strip()


def redis(cmd, service=REDIS, cwd=COMPOSE_DIR):
    return compose_exec(service, 'redis-cli -a "$REDIS_PASSWORD" --no-auth-warning ' + cmd, cwd)


def sql(statement, service=MYSQL, cwd=COMPOSE_DIR):
    # 语句里有中文：不转义成 \uXXXX，并用 utf8mb4 连接
    return compose_exec(service, 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot -N --default-character-set=utf8mb4 ry-vue -e '
                        + json.dumps(statement, ensure_ascii=False), cwd)


def psql(statement):
    """公共 AI 平台库：兑换码"""
    return sql(statement, "platform-mysql", PLATFORM_DIR)


def encrypt_body(obj):
    aes_key = secrets.token_hex(16).encode()
    padder = padding.PKCS7(128).padder()
    data = padder.update(json.dumps(obj, ensure_ascii=False).encode()) + padder.finalize()
    enc = Cipher(algorithms.AES(aes_key), modes.ECB()).encryptor()
    body = base64.b64encode(enc.update(data) + enc.finalize()).decode()
    header = base64.b64encode(PUBLIC_KEY.encrypt(base64.b64encode(aes_key), rsa_padding.PKCS1v15())).decode()
    return body, header


def api(method, path, body=None, encrypt=False, token=None):
    headers = {"Content-Type": "application/json;charset=utf-8", "clientid": CLIENT_ID}
    data = None
    if body is not None:
        if encrypt:
            text, key = encrypt_body(body)
            headers["encrypt-key"] = key
            data = text.encode()
        else:
            data = json.dumps(body, ensure_ascii=False).encode()
    if token:
        headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(API + path, data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=60) as resp:
            return json.loads(resp.read().decode())
    except urllib.error.HTTPError as e:
        try:
            return json.loads(e.read().decode())
        except Exception:
            return {"code": e.code, "msg": str(e)}


def newapi_admin(method, path, body=None):
    req = urllib.request.Request(NEWAPI + path, method=method,
                                 data=None if body is None else json.dumps(body).encode(),
                                 headers={"Authorization": "Bearer " + NEWAPI_TOKEN, "New-Api-User": "1",
                                          "Content-Type": "application/json", "User-Agent": "redeem-e2e"})
    with urllib.request.urlopen(req, timeout=30) as resp:
        return json.loads(resp.read().decode())


def captcha():
    res = api("GET", "/auth/code")
    uuid = res["data"]["uuid"]
    return uuid, redis("GET global:captcha_codes:" + uuid).strip().strip('"')


def clear_limits():
    # 门户和平台两边都有限流（平台收推广访问记录）
    for service, cwd in {(REDIS, COMPOSE_DIR), ("platform-redis", PLATFORM_DIR)}:
        for pattern in ("*rate_limit*", "*portal:sms:*", "*repeat_submit*"):
            keys = [k for k in redis("--scan --pattern '%s'" % pattern, service, cwd).split("\n") if k]
            if keys:
                redis("DEL " + " ".join(keys), service, cwd)


def cleanup():
    psql("delete from portal_redeem_code where batch_no = '%s'" % BATCH)
    user_id = sql("select user_id from sys_user where user_name = '%s' or phone_number = '%s' limit 1" % (PHONE, PHONE))
    if user_id.isdigit():
        newapi_id = sql("select newapi_user_id from portal_newapi_account where user_id = %s" % user_id)
        if newapi_id.isdigit():
            try:
                newapi_admin("POST", "/api/user/manage", {"id": int(newapi_id), "action": "delete"})
            except Exception as e:
                print("  ! 删除 Token 平台测试账号失败：%s" % e)
        sql("delete from portal_newapi_account where user_id = %s" % user_id)
    sql("delete from sys_user where user_name = '%s' or phone_number = '%s'" % (PHONE, PHONE))
    sql("delete from sys_logininfor where user_name = '%s'" % PHONE)
    clear_limits()


def redeem(code, token):
    clear_limits()
    return api("POST", "/portal/user/redeem", {"code": code}, token=token)


print("== [%s] %s" % (EDITION, API))
cleanup()
try:
    for i, (code, status, expire) in enumerate(CODES.values()):
        psql("insert into portal_redeem_code (code_id, code, batch_no, batch_name, amount, status, expire_time, create_time) "
            "values (%d, '%s', '%s', 'E2E 测试', 0.01, '%s', %s, now())" % (1778049999999999001 + i, code, BATCH, status, expire))

    res = api("POST", "/portal/user/redeem", {"code": CODES["ok"][0]})
    check("未登录不能兑换", res.get("code") == 401, res.get("msg"))

    res = api("POST", "/auth/sms/send", dict(zip(("uuid", "code"), captcha()), phone=PHONE))
    code = (res.get("data") or {}).get("code")
    res = api("POST", "/auth/phone/register", {"phone": PHONE, "smsCode": code, "password": PASSWORD}, encrypt=True)
    check("注册测试账号", res.get("code") == 200, res.get("msg"))
    uuid, answer = captcha()
    res = api("POST", "/auth/login", {"username": PHONE, "password": PASSWORD, "code": answer, "uuid": uuid,
                                      "clientId": CLIENT_ID, "grantType": "password"}, encrypt=True)
    token = (res.get("data") or {}).get("access_token")
    check("登录测试账号", bool(token), res.get("msg"))

    res = redeem(CODES["ok"][0], token)
    data = res.get("data") or {}
    check("兑换成功", res.get("code") == 200 and float(data.get("amount", 0)) == 0.01, res.get("msg"))
    check("返回兑换后余额", data.get("balance") is not None and float(data["balance"]) >= 0.01, data.get("balance"))
    row = psql("select concat_ws('|', status, used_quota, used_by is not null, ifnull(used_source, 'NULL')) "
               "from portal_redeem_code where code = '%s'" % CODES["ok"][0])
    check("兑换码标记已使用并记下额度和来源版本", row == "1|735|1|" + ("NULL" if EDITION == "ai" else EDITION), row)
    res = api("GET", "/portal/user/token", token=token)
    check("Token 账号余额到账", res.get("code") == 200 and float((res.get("data") or {}).get("balance", 0)) >= 0.01,
          (res.get("data") or {}).get("balance"))

    res = redeem(CODES["ok"][0], token)
    check("重复兑换被拒", res.get("code") != 200 and "使用过" in (res.get("msg") or ""), res.get("msg"))
    res = redeem(CODES["void"][0], token)
    check("作废的兑换码被拒", res.get("code") != 200 and "作废" in (res.get("msg") or ""), res.get("msg"))
    res = redeem(CODES["expired"][0], token)
    check("过期的兑换码被拒", res.get("code") != 200 and "截止" in (res.get("msg") or ""), res.get("msg"))
    res = redeem("ABC", token)
    check("格式不对被拒", res.get("code") != 200 and "格式" in (res.get("msg") or ""), res.get("msg"))
    res = redeem("ZZZZ-ZZZZ-ZZZZ-ZZZZ", token)
    check("不存在的兑换码被拒", res.get("code") != 200 and "不存在" in (res.get("msg") or ""), res.get("msg"))
    res = redeem(" e2eb bbbb-bbbbbbbb ", token)
    check("小写、空格、少短横线也能兑换", res.get("code") == 200, res.get("msg"))

    res = api("GET", "/portal/user/redeem/list?pageNum=1&pageSize=10", token=token)
    rows = (res.get("data") or {}).get("rows") or []
    check("兑换记录两条", len(rows) == 2, len(rows))
    check("兑换记录不含批次和备注", all(not r.get("batchName") and not r.get("batchNo") and not r.get("remark") for r in rows))

    for path in ("/portal/redeemCode/list",):
        res = api("GET", path, token=token)
        check("门户用户不能调 " + path, res.get("code") != 200, "%s %s" % (res.get("code"), res.get("msg")))
finally:
    cleanup()
    codes_left = psql("select count(*) from portal_redeem_code where batch_no='%s'" % BATCH)
    users_left = sql("select count(*) from sys_user where user_name='%s'" % PHONE)
    left = str(int(codes_left) + int(users_left)) if codes_left.isdigit() and users_left.isdigit() else "?"
    print("== 清理测试数据：%s" % ("完成" if left == "0" else "还剩 %s 条，请检查" % left))

passed = sum(1 for r in results if r)
print("== 结果 %d/%d 通过" % (passed, len(results)))
sys.exit(0 if passed == len(results) else 1)

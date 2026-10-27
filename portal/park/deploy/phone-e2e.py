#!/usr/bin/env python3
"""手机号注册 / 验证码登录（未注册即自动注册）/ 找回密码 / 绑定手机号 端到端测试（在服务器上跑，从不发真实短信）。
测试模式（没配阿里云短信）走发送接口，验证码随响应返回；真实短信模式不给测试号码发短信，
验证码直接写进 Redis（和发送接口写的位置、格式一样），再走后面的注册、登录、找回密码流程。

用法：python3 /opt/aiupopc/phone-e2e.py ai|park|edu（统一认证开启后门户不再本地注册，测 ai；门户关掉统一认证时才测 park / edu）
造三个测试手机号（13800000001 / 13800000002 / 13800000003）走完整流程，结束时删除测试账号和相关缓存。
请求体加密方式与门户前端一致：随机 AES 密钥经 RSA 公钥加密放在 encrypt-key 头里，正文为 AES/ECB/PKCS7 后的 base64。
"""
import base64
import json
import os
import secrets
import subprocess
import sys
import time
import urllib.error
import urllib.request

from cryptography.hazmat.primitives import padding, serialization
from cryptography.hazmat.primitives.asymmetric import padding as rsa_padding
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes

EDITION = sys.argv[1] if len(sys.argv) > 1 else "ai"
if EDITION == "ai":
    BASE_DIR, COMPOSE_DIR, REDIS, MYSQL = "/opt/aiupopc-platform", "/opt/aiupopc-platform/ruoyi", "platform-redis", "platform-mysql"
elif EDITION == "park":
    BASE_DIR, COMPOSE_DIR, REDIS, MYSQL = "/opt/aiupopc", "/opt/aiupopc/ruoyi", "redis", "mysql"
else:
    BASE_DIR, COMPOSE_DIR, REDIS, MYSQL = "/opt/aiupopc-campus", "/opt/aiupopc-campus/ruoyi", "campus-redis", "campus-mysql"
CLIENT_ID = "e5cd7e4891bf95d1d19206ce24a7b32e"
PHONE_A, PHONE_B, PHONE_C = "13800000001", "13800000002", "13800000003"
PASSWORD, NEW_PASSWORD = "Test@" + secrets.token_hex(4), "New@" + secrets.token_hex(4)


def env_value(path, key):
    with open(path, encoding="utf-8") as f:
        for line in f:
            if line.startswith(key + "="):
                return line.split("=", 1)[1].strip()
    raise SystemExit("%s 里没有 %s" % (path, key))


HOST = env_value(BASE_DIR + "/config.env", "PORTAL_HOST")
# 测试模式：没配阿里云短信，验证码随发送接口返回；真实短信模式下验证码不会出现在响应里
MOCK = env_value(COMPOSE_DIR + "/.env", "PORTAL_SMS_MOCK") == "true"
API = "https://%s/prod-api" % HOST
PUBLIC_KEY = serialization.load_der_public_key(base64.b64decode(env_value(BASE_DIR + "/secrets.env", "API_REQUEST_PUBLIC_KEY")))

results = []


def check(name, ok, detail=""):
    results.append(ok)
    print("  %s %s%s" % ("✓" if ok else "✗", name, ("  (" + str(detail)[:120] + ")") if detail else ""))


def compose_exec(service, cmd):
    return subprocess.run(["docker", "compose", "exec", "-T", service, "sh", "-c", cmd], cwd=COMPOSE_DIR,
                          capture_output=True, text=True, stdin=subprocess.DEVNULL).stdout.strip()


def redis(cmd):
    return compose_exec(REDIS, 'redis-cli -a "$REDIS_PASSWORD" --no-auth-warning ' + cmd)


def sql(statement):
    return compose_exec(MYSQL, 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot -N ry-vue -e ' + json.dumps(statement))


def encrypt_body(obj):
    aes_key = secrets.token_hex(16).encode()  # 32 个十六进制字符，与前端一致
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
        with urllib.request.urlopen(req, timeout=30) as resp:
            return json.loads(resp.read().decode())
    except urllib.error.HTTPError as e:
        try:
            return json.loads(e.read().decode())
        except Exception:
            return {"code": e.code, "msg": str(e)}


def captcha():
    """图形验证码是数学题图片，测试直接从 Redis 读答案"""
    res = api("GET", "/auth/code")
    uuid = res["data"]["uuid"]
    answer = redis("GET global:captcha_codes:" + uuid).strip().strip('"')
    return uuid, answer


def clear_limits():
    for pattern in ("*rate_limit*", "*portal:sms:*"):
        keys = [k for k in redis("--scan --pattern '%s'" % pattern).split("\n") if k]
        if keys:
            redis("DEL " + " ".join(keys))


def send_code(phone):
    uuid, answer = captcha()
    res = api("POST", "/auth/sms/send", {"phone": phone, "code": answer, "uuid": uuid})
    return res


def get_code(phone):
    """拿一个可用的短信验证码：测试模式走发送接口；真实短信模式不发短信，直接写进 Redis（5 分钟有效）"""
    if MOCK:
        return send_code(phone)["data"]["code"]
    code = "%06d" % secrets.randbelow(1000000)
    redis("SET global:captcha_codes:%s '\"%s\"' EX 300" % (phone, code))
    return code


PHONES = (PHONE_A, PHONE_B, PHONE_C, "13900000009")


def cleanup():
    names = ",".join("'%s'" % p for p in PHONES)
    sql("delete from sys_user where user_name in (%s) or phone_number in (%s)" % (names, names))
    sql("delete from sys_login_info where user_name in (%s)" % names)
    redis("DEL " + " ".join("global:captcha_codes:" + p for p in PHONES))
    clear_limits()


print("== [%s] %s" % (EDITION, API))
cleanup()
try:
    if MOCK:
        print("== 发验证码（测试模式应直接返回验证码）")
        res = send_code(PHONE_A)
        code = (res.get("data") or {}).get("code")
        check("发送成功并返回验证码", res.get("code") == 200 and bool(code), res.get("msg"))
        res2 = send_code(PHONE_A)
        check("1 分钟内再发被限流", res2.get("code") != 200 and "频繁" in (res2.get("msg") or ""), res2.get("msg"))
    else:
        print("== 真实短信模式：不给测试号码发短信，验证码直接写进缓存")
        code = get_code(PHONE_A)
    bad = api("POST", "/auth/sms/send", {"phone": "12345", "code": "1", "uuid": "x"})
    check("手机号格式校验", bad.get("code") != 200, bad.get("msg"))

    print("== 手机号注册")
    res = api("POST", "/auth/phone/register", {"phone": PHONE_A, "smsCode": "000000", "password": PASSWORD}, encrypt=True)
    check("验证码错误被拒", res.get("code") != 200, res.get("msg"))
    res = api("POST", "/auth/phone/register", {"phone": PHONE_A, "smsCode": code, "password": PASSWORD}, encrypt=True)
    check("注册成功", res.get("code") == 200, res.get("msg"))
    row = sql("select user_name, nick_name, phone_number, user_type from sys_user where user_name='%s'" % PHONE_A)
    check("账号名=手机号、昵称自动生成", row.startswith(PHONE_A) and "用户" in row and PHONE_A in row.split("\t")[2], row)
    plain = api("POST", "/auth/phone/register", {"phone": PHONE_A, "smsCode": code, "password": PASSWORD})
    check("不加密的请求被拒绝", plain.get("code") in (403, 500) and plain.get("code") != 200, plain.get("msg"))
    clear_limits()
    if MOCK:
        # 测试模式：验证码会随响应返回，已注册的手机号不再发码（不能验证码登录、找回密码）
        res = send_code(PHONE_A)
        check("测试模式下已注册手机号不发验证码", res.get("code") != 200 and "密码登录" in (res.get("msg") or ""), res.get("msg"))
    else:
        code = get_code(PHONE_A)
        res = api("POST", "/auth/phone/register", {"phone": PHONE_A, "smsCode": code, "password": PASSWORD}, encrypt=True)
        check("重复注册被拒", res.get("code") != 200 and "已注册" in (res.get("msg") or ""), res.get("msg"))

    print("== 手机号 + 验证码登录")
    clear_limits()
    res = api("POST", "/auth/login", {"phoneNumber": PHONE_A, "smsCode": "000000", "clientId": CLIENT_ID, "grantType": "sms"}, encrypt=True)
    check("验证码错误登录失败", res.get("code") != 200, res.get("msg"))
    if not MOCK:
        code = get_code(PHONE_A)
        res = api("POST", "/auth/login", {"phoneNumber": PHONE_A, "smsCode": code, "clientId": CLIENT_ID, "grantType": "sms"}, encrypt=True)
        check("验证码登录成功", bool((res.get("data") or {}).get("access_token")), res.get("msg"))
        again = api("POST", "/auth/login", {"phoneNumber": PHONE_A, "smsCode": code, "clientId": CLIENT_ID, "grantType": "sms"}, encrypt=True)
        check("验证码用过即作废", again.get("code") != 200, again.get("msg"))

    print("== 验证码登录即注册")
    clear_limits()
    unreg = api("POST", "/auth/login", {"phoneNumber": "13900000009", "smsCode": "123456", "clientId": CLIENT_ID, "grantType": "sms"}, encrypt=True)
    check("未注册手机号没有有效验证码：登录失败", unreg.get("code") != 200, unreg.get("msg"))
    check("也不会建号", sql("select count(*) from sys_user where phone_number='13900000009'") == "0")
    code = get_code(PHONE_C)
    res = api("POST", "/auth/login", {"phoneNumber": PHONE_C, "smsCode": "000000", "clientId": CLIENT_ID, "grantType": "sms"}, encrypt=True)
    check("验证码错误：不建号", res.get("code") != 200 and sql("select count(*) from sys_user where phone_number='%s'" % PHONE_C) == "0", res.get("msg"))
    res = api("POST", "/auth/login", {"phoneNumber": PHONE_C, "smsCode": code, "clientId": CLIENT_ID, "grantType": "sms"}, encrypt=True)
    token_c = (res.get("data") or {}).get("access_token")
    check("验证码正确：自动建号并登录", bool(token_c), res.get("msg"))
    row = sql("select user_name, nick_name, phone_number, user_type from sys_user where phone_number='%s'" % PHONE_C)
    check("账号名=手机号、昵称「用户」+尾号", row.split("\t")[:3] == [PHONE_C, "用户" + PHONE_C[-4:], PHONE_C], row)
    # 登录日志是异步写的；SQL 里不放中文（sql() 用 json.dumps 转义，中文会被转成编码），取出来再比
    logs = ""
    for _ in range(5):
        logs = sql("select msg from sys_login_info where user_name='%s'" % PHONE_C)
        if "自动注册" in logs:
            break
        time.sleep(1)
    check("记了一条自动注册日志", logs.count("自动注册") == 1, logs.replace("\n", " / ")[:80])
    info = api("GET", "/system/user/getInfo", token=token_c)
    check("新账号能正常取用户信息", ((info.get("data") or {}).get("user") or {}).get("userName") == PHONE_C, info.get("msg"))
    code = get_code(PHONE_C)
    res = api("POST", "/auth/login", {"phoneNumber": PHONE_C, "smsCode": code, "clientId": CLIENT_ID, "grantType": "sms"}, encrypt=True)
    check("再次验证码登录：还是同一个账号、不重复建号", bool((res.get("data") or {}).get("access_token"))
          and sql("select count(*) from sys_user where phone_number='%s'" % PHONE_C) == "1", res.get("msg"))

    print("== 手机号 + 密码登录")
    uuid, answer = captcha()
    res = api("POST", "/auth/login", {"username": PHONE_A, "password": PASSWORD, "code": answer, "uuid": uuid, "clientId": CLIENT_ID, "grantType": "password"}, encrypt=True)
    token = (res.get("data") or {}).get("access_token")
    check("密码登录成功", bool(token), res.get("msg"))
    info = api("GET", "/system/user/getInfo", token=token)
    user = (info.get("data") or {}).get("user") or {}
    check("getInfo 返回手机号（打码）", user.get("userName") == PHONE_A and "****" in (user.get("phoneNumber") or ""), user.get("phoneNumber"))

    print("== 找回密码")
    clear_limits()
    password = PASSWORD
    if MOCK:
        res = api("POST", "/auth/password/reset", {"phone": PHONE_A, "smsCode": "123456", "password": NEW_PASSWORD}, encrypt=True)
        check("测试模式下不能找回密码", res.get("code") != 200 and "密码登录" in (res.get("msg") or ""), res.get("msg"))
    else:
        code = get_code(PHONE_A)
        res = api("POST", "/auth/password/reset", {"phone": PHONE_A, "smsCode": code, "password": NEW_PASSWORD}, encrypt=True)
        check("重置成功", res.get("code") == 200, res.get("msg"))
        old = api("GET", "/system/user/getInfo", token=token)
        check("重置后旧登录态失效", old.get("code") == 401, old.get("msg"))
        uuid, answer = captcha()
        res = api("POST", "/auth/login", {"username": PHONE_A, "password": NEW_PASSWORD, "code": answer, "uuid": uuid, "clientId": CLIENT_ID, "grantType": "password"}, encrypt=True)
        token = (res.get("data") or {}).get("access_token")
        check("新密码登录成功", bool(token), res.get("msg"))
        uuid, answer = captcha()
        res = api("POST", "/auth/login", {"username": PHONE_A, "password": PASSWORD, "code": answer, "uuid": uuid, "clientId": CLIENT_ID, "grantType": "password"}, encrypt=True)
        check("旧密码登录失败", res.get("code") != 200, res.get("msg"))
        password = NEW_PASSWORD
        clear_limits()
        code = get_code("13900000009")
        res = api("POST", "/auth/password/reset", {"phone": "13900000009", "smsCode": code, "password": NEW_PASSWORD}, encrypt=True)
        check("未注册手机号不能重置", res.get("code") != 200 and "没有注册" in (res.get("msg") or ""), res.get("msg"))

    print("== 绑定 / 更换手机号")
    clear_limits()
    nologin = api("POST", "/auth/phone/bind", {"phone": PHONE_B, "smsCode": "123456"})
    check("未登录不能绑定", nologin.get("code") == 401, nologin.get("msg"))
    code = get_code(PHONE_B)
    res = api("POST", "/auth/phone/bind", {"phone": PHONE_B, "smsCode": code}, token=token)
    check("更换手机号成功", res.get("code") == 200, res.get("msg"))
    row = sql("select phone_number from sys_user where user_name='%s'" % PHONE_A)
    check("数据库已更新", row == PHONE_B, row)
    uuid, answer = captcha()
    res = api("POST", "/auth/login", {"username": PHONE_B, "password": password, "code": answer, "uuid": uuid, "clientId": CLIENT_ID, "grantType": "password"}, encrypt=True)
    check("老账号用新绑定的手机号 + 密码登录", bool((res.get("data") or {}).get("access_token")), res.get("msg"))
finally:
    print("== 清理测试账号")
    cleanup()
    left = sql("select count(*) from sys_user where user_name in (%s)" % ",".join("'%s'" % p for p in PHONES))
    print("  剩余测试账号：%s" % left)

print("== 结果：%d / %d 通过" % (sum(results), len(results)))
sys.exit(0 if all(results) else 1)

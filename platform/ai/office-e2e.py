#!/usr/bin/env python3
"""AI 办公专区端到端测试（在服务器上跑；门户需处于短信测试模式）。

用法：python3 /opt/aiupopc-platform/office-e2e.py ai|park|edu [访问域名]
      ai 为公共 AI 平台；park / edu 走各自门户，AI 办公数据由门户转到公共 AI 平台（测试数据在平台库里准备和核对）。
覆盖：产品公开接口不泄露跳转地址、推广访问与点击记录、「了解产品」跳转、试用/采购咨询提交与限制、
我的咨询、后台接口权限。用临时手机号 13800000003、渠道 e2e-office、产品「E2E 测试产品」，结束时全部删除。
请求体加密方式与门户前端一致（同 phone-e2e.py）。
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
PHONE = "13800000003"
PASSWORD = "Test@" + secrets.token_hex(4)
REF, REF_OFF = "e2e-office", "e2e-office-off"
PRODUCT_ID, QIANWEN_ID = 1778039999999999001, 1778030000000000001
COMPANY = "E2E 测试单位"


def env_value(path, key):
    with open(path, encoding="utf-8") as f:
        for line in f:
            if line.startswith(key + "="):
                return line.split("=", 1)[1].strip()
    raise SystemExit("%s 里没有 %s" % (path, key))


HOST = sys.argv[2] if len(sys.argv) > 2 else env_value(BASE_DIR + "/config.env", "PORTAL_HOST")
API = "https://%s/prod-api" % HOST
PUBLIC_KEY = serialization.load_der_public_key(base64.b64decode(env_value(BASE_DIR + "/secrets.env", "API_REQUEST_PUBLIC_KEY")))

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
    """公共 AI 平台库：产品、推广渠道与访问记录、咨询线索"""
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
        with urllib.request.urlopen(req, timeout=30) as resp:
            return json.loads(resp.read().decode())
    except urllib.error.HTTPError as e:
        try:
            return json.loads(e.read().decode())
        except Exception:
            return {"code": e.code, "msg": str(e)}


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


def location_of(path):
    """GET 但不跟随跳转，返回 (状态码, Location)"""
    opener = urllib.request.build_opener(NoRedirect)
    try:
        resp = opener.open(urllib.request.Request(API + path, headers={"User-Agent": "office-e2e"}), timeout=30)
        return resp.status, resp.headers.get("Location")
    except urllib.error.HTTPError as e:
        return e.code, e.headers.get("Location")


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


def count(statement):
    out = psql(statement)
    return int(out) if out.isdigit() else -1


def cleanup():
    psql("delete from portal_office_lead where company_name = '%s' or product_id = %d" % (COMPANY, PRODUCT_ID))
    psql("delete from portal_promo_event where ref_code in ('%s','%s') or product_id = %d" % (REF, REF_OFF, PRODUCT_ID))
    psql("delete from portal_promo_channel where code in ('%s','%s')" % (REF, REF_OFF))
    psql("delete from portal_office_product where product_id = %d" % PRODUCT_ID)
    sql("delete from sys_user where user_name = '%s' or phone_number = '%s'" % (PHONE, PHONE))
    sql("delete from sys_logininfor where user_name = '%s'" % PHONE)
    redis("DEL global:captcha_codes:%s" % PHONE)
    clear_limits()


print("== [%s] %s" % (EDITION, API))
cleanup()
try:
    print("== 产品公开接口")
    res = api("GET", "/portal/open/office/list")
    items = res.get("data") or []
    check("上架产品可见", res.get("code") == 200 and any(p["productId"] == str(QIANWEN_ID) or p["productId"] == QIANWEN_ID for p in items),
          [p["name"] for p in items])
    check("不返回跳转地址和备注", all(not p.get("promoUrl") and not p.get("officialUrl") and not p.get("remark") for p in items))
    res = api("GET", "/portal/open/office/999")
    check("不存在的产品返回失败", res.get("code") != 200, res.get("msg"))

    print("== 推广访问记录")
    psql("insert into portal_promo_channel (channel_id, code, name, status, create_time) values "
        "(1778039999999999101, '%s', 'E2E 渠道', '0', now()), (1778039999999999102, '%s', 'E2E 停用渠道', '1', now())" % (REF, REF_OFF))
    api("POST", "/portal/open/office/visit", {"refCode": REF, "page": "/office"})
    check("有效渠道记一次访问", count("select count(*) from portal_promo_event where ref_code='%s' and event_type='visit'" % REF) == 1)
    api("POST", "/portal/open/office/visit", {"refCode": REF_OFF, "page": "/office"})
    api("POST", "/portal/open/office/visit", {"refCode": "not-exist-code", "page": "/office"})
    check("停用或不存在的渠道不记录",
          count("select count(*) from portal_promo_event where ref_code in ('%s','not-exist-code')" % REF_OFF) == 0)
    visitor = psql("select visitor from portal_promo_event where ref_code='%s' limit 1" % REF)
    check("访客标识是摘要不是 IP", len(visitor) == 32 and "." not in visitor, visitor)

    print("== 了解产品跳转")
    psql("insert into portal_office_product (product_id, name, vendor, category, trial_enabled, official_url, status, sort, create_time) "
        "values (%d, 'E2E 测试产品', 'E2E', '1', 'Y', 'https://example.com/e2e', '0', 99, now())" % PRODUCT_ID)
    status, loc = location_of("/portal/open/office/go/%d?ref=%s" % (PRODUCT_ID, REF))
    check("有链接时跳到官网", status in (301, 302) and loc == "https://example.com/e2e", "%s %s" % (status, loc))
    check("点击带上渠道",
          count("select count(*) from portal_promo_event where event_type='click' and product_id=%d and ref_code='%s'" % (PRODUCT_ID, REF)) == 1)
    psql("update portal_office_product set promo_url = 'https://example.com/channel' where product_id = %d" % PRODUCT_ID)
    status, loc = location_of("/portal/open/office/go/%d" % PRODUCT_ID)
    check("渠道链接优先于官网", loc == "https://example.com/channel", loc)
    status, loc = location_of("/portal/open/office/go/%d" % QIANWEN_ID)
    check("没配链接时回到产品页", status in (301, 302) and (loc or "").endswith("/office/%d" % QIANWEN_ID), "%s %s" % (status, loc))
    psql("update portal_office_product set status = '1' where product_id = %d" % PRODUCT_ID)
    status, loc = location_of("/portal/open/office/go/%d" % PRODUCT_ID)
    check("下架产品不跳外链", not (loc or "").startswith("https://example.com"), loc)
    psql("update portal_office_product set status = '0' where product_id = %d" % PRODUCT_ID)

    print("== 咨询提交")
    lead = {"productId": str(PRODUCT_ID), "leadType": "1", "companyName": COMPANY, "contactName": "测试",
            "contactPhone": PHONE, "seats": 5, "message": "e2e", "refCode": REF}
    res = api("POST", "/portal/user/office/lead", lead)
    check("未登录不能提交", res.get("code") == 401, res.get("msg"))

    res = api("POST", "/auth/sms/send", dict(zip(("uuid", "code"), captcha()), phone=PHONE))
    code = (res.get("data") or {}).get("code")
    res = api("POST", "/auth/phone/register", {"phone": PHONE, "smsCode": code, "password": PASSWORD}, encrypt=True)
    check("注册测试账号", res.get("code") == 200, res.get("msg"))
    uuid, answer = captcha()
    res = api("POST", "/auth/login", {"username": PHONE, "password": PASSWORD, "code": answer, "uuid": uuid,
                                      "clientId": CLIENT_ID, "grantType": "password"}, encrypt=True)
    token = (res.get("data") or {}).get("access_token")
    check("登录测试账号", bool(token), res.get("msg"))

    res = api("POST", "/portal/user/office/lead", lead, token=token)
    check("提交试用申请", res.get("code") == 200, res.get("msg"))
    row = psql("select concat_ws('|', product_name, ref_code, status, lead_type) from portal_office_lead where company_name='%s'" % COMPANY)
    check("线索记下产品名、渠道、状态", row == "E2E 测试产品|%s|0|1" % REF, row)
    host = psql("select ifnull(source_host, 'NULL') from portal_office_lead where company_name='%s' and lead_type='1'" % COMPANY)
    check("线索记下来源站点", host == HOST, host)
    ext = psql("select concat_ws('|', ifnull(ext_source, 'NULL'), ext_user_id is not null) from portal_office_lead "
               "where company_name='%s' and lead_type='1'" % COMPANY)
    check("线索记下来源版本", ext == ("NULL|0" if EDITION == "ai" else EDITION + "|1"), ext)
    clear_limits()
    res = api("POST", "/portal/user/office/lead", lead, token=token)
    check("10 分钟内重复提交被拒", res.get("code") != 200 and "重复" in (res.get("msg") or ""), res.get("msg"))

    psql("update portal_office_product set trial_enabled = 'N' where product_id = %d" % PRODUCT_ID)
    clear_limits()
    res = api("POST", "/portal/user/office/lead", dict(lead, leadType="1", seats=6), token=token)
    check("不支持试用的产品不能申请试用", res.get("code") != 200, res.get("msg"))
    clear_limits()
    res = api("POST", "/portal/user/office/lead", dict(lead, leadType="2", refCode="not-exist-code"), token=token)
    check("采购咨询可以提交", res.get("code") == 200, res.get("msg"))
    ref = psql("select ifnull(ref_code, 'NULL') from portal_office_lead where company_name='%s' and lead_type='2'" % COMPANY)
    check("无效渠道编码不入库", ref == "NULL", ref)
    clear_limits()
    res = api("POST", "/portal/user/office/lead", dict(lead, leadType="3"), token=token)
    check("非法咨询类型被拒", res.get("code") != 200, res.get("msg"))

    res = api("GET", "/portal/user/office/lead/list?pageNum=1&pageSize=10", token=token)
    rows = (res.get("data") or {}).get("rows") or []
    check("我的咨询能看到两条", len(rows) == 2, len(rows))
    check("我的咨询不含跟进记录和渠道", all(not r.get("followNote") and not r.get("refCode") for r in rows))

    print("== 后台接口权限")
    for path in ("/portal/officeLead/list", "/portal/officeProduct/list", "/portal/promoChannel/list"):
        res = api("GET", path, token=token)
        check("门户用户不能调 " + path, res.get("code") != 200, "%s %s" % (res.get("code"), res.get("msg")))
finally:
    cleanup()
    left = count("select (select count(*) from portal_office_lead where company_name='%s') + "
                 "(select count(*) from portal_promo_channel where code in ('%s','%s')) + "
                 "(select count(*) from portal_office_product where product_id=%d)" % (COMPANY, REF, REF_OFF, PRODUCT_ID))
    users = sql("select count(*) from sys_user where user_name='%s'" % PHONE)
    left += int(users) if users.isdigit() else 1
    print("== 清理测试数据：%s" % ("完成" if left == 0 else "还剩 %d 条，请检查" % left))

passed = sum(1 for r in results if r)
print("== 结果 %d/%d 通过" % (passed, len(results)))
sys.exit(0 if passed == len(results) else 1)

"""端到端测试的公共部分：三个站点（ai = 公共 AI 平台，park = 园区版，edu = 校园版）的接口调用、数据库与 Redis，
以及统一认证下的测试账号：在 AI 平台注册登录，再用平台签发的一次性票据登录到门户。

服务器上与各测试脚本放在一起（/opt/aiupopc-platform/），由 office-e2e.py、redeem-e2e.py、auth-e2e.py、notify-e2e.py 等引用。
测试账号的短信验证码直接写进 Redis、不调发送接口：测试模式和真实短信模式都能跑，也不会给测试号码真发短信。
请求体加密方式与门户前端一致。
"""
import base64
import json
import secrets
import subprocess
import urllib.error
import urllib.parse
import urllib.request

from cryptography.hazmat.primitives import padding, serialization
from cryptography.hazmat.primitives.asymmetric import padding as rsa_padding
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes

CLIENT_ID = "e5cd7e4891bf95d1d19206ce24a7b32e"
SITES = {
    "ai": ("/opt/aiupopc-platform", "platform-redis", "platform-mysql"),
    "park": ("/opt/aiupopc", "redis", "mysql"),
    "edu": ("/opt/aiupopc-campus", "campus-redis", "campus-mysql"),
}


def env_value(path, key):
    with open(path, encoding="utf-8") as f:
        for line in f:
            if line.startswith(key + "="):
                return line.split("=", 1)[1].strip().strip('"').strip("'")
    raise SystemExit("%s 里没有 %s" % (path, key))


class Site:
    """一个站点：接口地址、请求加密公钥、数据库与 Redis"""

    def __init__(self, name, host=None):
        self.name = name
        self.base_dir, self.redis_service, self.mysql_service = SITES[name]
        self.compose_dir = self.base_dir + "/ruoyi"
        self.host = host or env_value(self.base_dir + "/config.env", "PORTAL_HOST")
        self.api_base = "https://%s/prod-api" % self.host
        self.public_key = serialization.load_der_public_key(
            base64.b64decode(env_value(self.base_dir + "/secrets.env", "API_REQUEST_PUBLIC_KEY")))

    def exec(self, service, cmd):
        return subprocess.run(["docker", "compose", "exec", "-T", service, "sh", "-c", cmd], cwd=self.compose_dir,
                              capture_output=True, text=True, stdin=subprocess.DEVNULL).stdout.strip()

    def redis(self, cmd):
        return self.exec(self.redis_service, 'redis-cli -a "$REDIS_PASSWORD" --no-auth-warning ' + cmd)

    def sql(self, statement):
        # 语句里有中文：不转义成 \\uXXXX，并用 utf8mb4 连接
        return self.exec(self.mysql_service, 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot -N --default-character-set=utf8mb4 ry-vue -e '
                         + json.dumps(statement, ensure_ascii=False))

    def clear_limits(self):
        for pattern in ("*rate_limit*", "*portal:sms:*", "*repeat_submit*"):
            keys = [k for k in self.redis("--scan --pattern '%s'" % pattern).split("\n") if k]
            if keys:
                self.redis("DEL " + " ".join(keys))

    def _encrypt(self, obj):
        aes_key = secrets.token_hex(16).encode()
        padder = padding.PKCS7(128).padder()
        data = padder.update(json.dumps(obj, ensure_ascii=False).encode()) + padder.finalize()
        enc = Cipher(algorithms.AES(aes_key), modes.ECB()).encryptor()
        body = base64.b64encode(enc.update(data) + enc.finalize()).decode()
        header = base64.b64encode(self.public_key.encrypt(base64.b64encode(aes_key), rsa_padding.PKCS1v15())).decode()
        return body, header

    def api(self, method, path, body=None, encrypt=False, token=None, params=None):
        headers = {"Content-Type": "application/json;charset=utf-8", "clientid": CLIENT_ID}
        data = None
        if body is not None:
            if encrypt:
                text, key = self._encrypt(body)
                headers["encrypt-key"] = key
                data = text.encode()
            else:
                data = json.dumps(body, ensure_ascii=False).encode()
        if token:
            headers["Authorization"] = "Bearer " + token
        url = self.api_base + path + ("?" + urllib.parse.urlencode(params) if params else "")
        req = urllib.request.Request(url, data=data, method=method, headers=headers)
        try:
            with urllib.request.urlopen(req, timeout=60) as resp:
                return json.loads(resp.read().decode())
        except urllib.error.HTTPError as e:
            try:
                return json.loads(e.read().decode())
            except Exception:
                return {"code": e.code, "msg": str(e)}

    def captcha(self):
        res = self.api("GET", "/auth/code")
        uuid = res["data"]["uuid"]
        return uuid, self.redis("GET global:captcha_codes:" + uuid).strip().strip('"')

    def sms_code(self, phone):
        """给测试手机号备一个短信验证码（5 分钟有效）：不调发送接口，真实短信模式下那样会真发到这个号码"""
        code = "%06d" % secrets.randbelow(1000000)
        self.redis("SET global:captcha_codes:%s '\"%s\"' EX 300" % (phone, code))
        return code

    def register_and_login(self, phone, password):
        """手机号注册并登录（只在账号中心或没开统一认证的站点可用），返回 (注册结果, 登录令牌)"""
        self.clear_limits()
        reg = self.api("POST", "/auth/phone/register", {"phone": phone, "smsCode": self.sms_code(phone), "password": password}, encrypt=True)
        uuid, answer = self.captcha()
        res = self.api("POST", "/auth/login", {"username": phone, "password": password, "code": answer, "uuid": uuid,
                                               "clientId": CLIENT_ID, "grantType": "password"}, encrypt=True)
        return reg, (res.get("data") or {}).get("access_token")

    def user_id(self, phone):
        uid = self.sql("select user_id from sys_user where user_name = '%s' or phone_number = '%s' limit 1" % (phone, phone))
        return uid if uid.isdigit() else None


def platform_ticket(ai, ai_token, target):
    """账号中心给门户签发的一次性票据"""
    res = ai.api("POST", "/portal/user/sso/ticket", token=ai_token, params={"target": target})
    return (res.get("data") or {}).get("ticket")


def central_login(ai, ai_token, site):
    """统一认证：平台签票据，门户换成自己的登录令牌；返回 (门户接口结果, 令牌)"""
    ticket = platform_ticket(ai, ai_token, site.name)
    site.clear_limits()
    res = site.api("POST", "/auth/platform/login", {"ticket": ticket, "clientId": CLIENT_ID})
    return res, (res.get("data") or {}).get("access_token")


def test_user(site, phone, password=None):
    """拿到一个能在该站点登录的测试账号令牌：ai 直接注册登录；门户先在平台注册登录，再统一登录到门户"""
    password = password or "Test@" + secrets.token_hex(4)
    ai = site if site.name == "ai" else Site("ai")
    reg, ai_token = ai.register_and_login(phone, password)
    if site.name == "ai" or not ai_token:
        return reg, ai_token
    res, token = central_login(ai, ai_token, site)
    return res, token


def newapi_delete_user(newapi_user_id):
    """在 Token 超市删除测试账号：直接删库里的用户和它的 API Key。
    new-api rc.41 起管理员删用户要网页二次验证，管理令牌删不了；测试账号只在这里删，真实用户不要用。"""
    uid = int(newapi_user_id)
    if uid <= 1:
        raise ValueError("不能删管理员")
    out = subprocess.run(["docker", "exec", "-i", "newapi-postgres-1", "psql", "-U", "newapi", "-d", "new-api",
                          "-At", "-v", "ON_ERROR_STOP=1"],
                         input="delete from tokens where user_id = %d; delete from users where id = %d and role < 10;" % (uid, uid),
                         capture_output=True, text=True, timeout=30)
    if out.returncode != 0:
        raise RuntimeError(out.stderr.strip())
    return {"success": True}


def cleanup_phone(phone, sites=("ai", "park", "edu")):
    """删掉各站点里这个手机号的测试账号：本地账号、统一认证关联、开通的 Token 账号、登录日志"""
    for name in sites:
        site = Site(name)
        uid = site.user_id(phone)
        if uid:
            newapi_id = site.sql("select newapi_user_id from portal_newapi_account where user_id = %s" % uid)
            if newapi_id.isdigit():
                try:
                    newapi_delete_user(newapi_id)
                except Exception as e:
                    print("  ! 删除 Token 超市测试账号失败：%s" % e)
            site.sql("delete from portal_newapi_account where user_id = %s" % uid)
            if name == "ai":
                # 审核、发券等测试给这个账号发的站内消息和通知短信记录（短信从不真发：测试号码被拦下）
                site.sql("delete from portal_sms_log where user_id = %s" % uid)
                site.sql("delete from portal_message where user_id = %s" % uid)
            else:
                site.sql("delete from portal_account_link where user_id = %s" % uid)
        site.sql("delete from sys_user where user_name = '%s' or phone_number = '%s'" % (phone, phone))
        site.sql("delete from sys_login_info where user_name = '%s'" % phone)
        site.redis("DEL global:captcha_codes:%s" % phone)
        site.clear_limits()

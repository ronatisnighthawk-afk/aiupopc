#!/usr/bin/env python3
"""只读：查某个手机号今天的短信发送记录（送达状态、错误码），不打印密钥。用法：python3 sms_detail.py 手机号"""
import base64
import datetime
import hashlib
import hmac
import json
import sys
import urllib.error
import urllib.parse
import urllib.request
import uuid

env = {}
for line in open("/opt/aiupopc-platform/secrets.env", encoding="utf-8"):
    if "=" in line and not line.startswith("#"):
        k, v = line.rstrip("\n").split("=", 1)
        env[k] = v
ak, secret = env["SMS_ACCESS_KEY_ID"], env["SMS_ACCESS_KEY_SECRET"]


def enc(s):
    return urllib.parse.quote(str(s), safe="~")


def call(action, **extra):
    params = {"AccessKeyId": ak, "Action": action, "Format": "JSON", "RegionId": "cn-hangzhou",
              "SignatureMethod": "HMAC-SHA1", "SignatureNonce": uuid.uuid4().hex, "SignatureVersion": "1.0",
              "Timestamp": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
              "Version": "2017-05-25", **extra}
    query = "&".join("%s=%s" % (enc(k), enc(params[k])) for k in sorted(params))
    sig = base64.b64encode(hmac.new((secret + "&").encode(), ("POST&%2F&" + enc(query)).encode(), hashlib.sha1).digest()).decode()
    req = urllib.request.Request("https://dysmsapi.aliyuncs.com/", data=("Signature=%s&%s" % (enc(sig), query)).encode(),
                                 method="POST", headers={"Content-Type": "application/x-www-form-urlencoded"})
    try:
        with urllib.request.urlopen(req, timeout=20) as r:
            return json.loads(r.read())
    except urllib.error.HTTPError as e:
        return json.loads(e.read() or b"{}")


phone = sys.argv[1]
today = datetime.datetime.now().strftime("%Y%m%d")
r = call("QuerySendDetails", PhoneNumber=phone, SendDate=today, PageSize=10, CurrentPage=1)
print("查询：%s %s，共 %s 条" % (r.get("Code"), r.get("Message", ""), r.get("TotalCount")))
state = {1: "等待运营商回执", 2: "发送失败", 3: "已送达"}
for d in (r.get("SmsSendDetailDTOs") or {}).get("SmsSendDetailDTO") or []:
    content = d.get("Content") or ""
    masked = "".join("*" if c.isdigit() else c for c in content)
    print("  %s | %s | 错误码 %s | %s" % (d.get("SendDate"), state.get(d.get("SendStatus"), d.get("SendStatus")),
                                       d.get("ErrCode"), masked[:60]))

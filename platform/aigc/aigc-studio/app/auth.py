"""登录会话：门户单点登录换到用户身份后，签一个 HttpOnly Cookie。

Cookie 内容是 {uid, exp} 的 base64 + HMAC-SHA256 签名，服务端不存会话。
"""
import base64
import hashlib
import hmac
import json
import time

from fastapi import HTTPException, Request

from . import config, store


def _b64(data: bytes) -> str:
    return base64.urlsafe_b64encode(data).decode("ascii").rstrip("=")


def _unb64(text: str) -> bytes:
    return base64.urlsafe_b64decode(text + "=" * (-len(text) % 4))


def _sign(payload: str) -> str:
    return _b64(hmac.new(config.SESSION_SECRET.encode(), payload.encode(), hashlib.sha256).digest())


def issue(uid: str) -> str:
    payload = _b64(json.dumps({"uid": uid, "exp": int(time.time()) + config.SESSION_DAYS * 86400}).encode())
    return payload + "." + _sign(payload)


def verify(token: str):
    if not token or "." not in token or not config.SESSION_SECRET:
        return None
    payload, sig = token.rsplit(".", 1)
    if not hmac.compare_digest(sig, _sign(payload)):
        return None
    try:
        data = json.loads(_unb64(payload))
    except ValueError:
        return None
    if int(data.get("exp") or 0) < time.time():
        return None
    return str(data.get("uid") or "") or None


def edition_of(request: Request) -> str:
    """按访问地址判断版本：park-studio → 园区/政府版，edu-studio → 校园版（Caddy 原样转发 Host）"""
    host = (request.headers.get("host") or "").split(":")[0].lower()
    return config.HOST_EDITION.get(host, config.DEFAULT_EDITION)


def optional_user(request: Request):
    uid = verify(request.cookies.get(config.SESSION_COOKIE, ""))
    user = store.get_user(uid) if uid else None
    # 会话只在签发它的版本地址下有效（浏览器本来也只把 Cookie 发给原地址，这里再兜一层）；
    # 统一认证的用户三个入口是同一个人，记录上的版本是最近一次登录的入口，不拿它来比
    if user and not store.is_unified(user["id"]) and user.get("edition") != edition_of(request):
        return None
    return user


def current_user(request: Request) -> dict:
    user = optional_user(request)
    if not user:
        raise HTTPException(401, "请先登录")
    return user


def admin_user(request: Request) -> dict:
    user = current_user(request)
    if not user.get("is_admin"):
        raise HTTPException(403, "需要平台管理员权限")
    return user

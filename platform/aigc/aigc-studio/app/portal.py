"""门户（统一身份）内部接口：票据换用户、查余额、查消耗记录。服务端之间调用，带共享密钥。

一个创作平台同时对接两个版本的门户（园区/政府版、校园版），每次调用都要指明版本。
"""
import httpx

from . import config


class PortalError(Exception):
    def __init__(self, message: str, transient: bool = False):
        super().__init__(message)
        # transient：门户暂时连不上，这一轮先停掉同一个展厅的后续补推，等下次再试
        self.transient = transient


async def _post(edition: str, path: str, body: dict) -> object:
    portal = config.PORTALS.get(edition)
    if not portal:
        raise PortalError("单点登录未配置")
    try:
        async with httpx.AsyncClient(base_url=portal["portal_api"], timeout=30.0) as c:
            r = await c.post(path, json=body, headers={"X-Sso-Secret": portal["sso_secret"]})
    except httpx.HTTPError as e:
        raise PortalError("连接门户失败：%s" % e, transient=True)
    try:
        data = r.json()
    except ValueError:
        raise PortalError("门户返回异常（HTTP %d）" % r.status_code, transient=True)
    if data.get("code") != 200:
        raise PortalError(data.get("msg") or "门户返回失败")
    return data.get("data")


async def exchange(edition: str, ticket: str) -> dict:
    return await _post(edition, "/portal/open/sso/exchange", {"ticket": ticket})


async def balance(edition: str, portal_user_id: str) -> dict:
    return await _post(edition, "/portal/open/sso/balance", {"userId": str(portal_user_id)})


async def member(edition: str, author: dict) -> dict:
    """作者在这个门户有没有账号（发布到它的作品展厅前确认）；author 是 {platformUserId} 或 {userId}"""
    return await _post(edition, "/portal/open/sso/member", author)


async def sync_work(edition: str, payload: dict) -> dict:
    """审核通过的作品同步进门户的作品展厅（action=publish），撤回、撤下、删除时下架（action=withdraw）"""
    return await _post(edition, "/portal/open/sso/work", payload)


async def logs(edition: str, portal_user_id: str, page: int = 1, size: int = 20) -> list:
    return await _post(edition, "/portal/open/sso/logs",
                       {"userId": str(portal_user_id), "page": str(page), "size": str(size)})

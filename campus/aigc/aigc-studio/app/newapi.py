"""new-api 客户端：统一视频接口 /v1/video/generations。"""
import json
from pathlib import Path

import httpx

from . import config


class NewAPIError(Exception):
    pass


def _client(timeout: float = 60.0) -> httpx.AsyncClient:
    cfg = config.load()
    if not cfg["base_url"]:
        raise NewAPIError("还没配置 new-api 地址，先去右上角「设置」填上")
    if not cfg["api_key"]:
        raise NewAPIError("还没配置 new-api 令牌，先去右上角「设置」填上")
    return httpx.AsyncClient(
        base_url=cfg["base_url"],
        headers={
            "Authorization": "Bearer " + cfg["api_key"],
            "Content-Type": "application/json",
            "Accept": "application/json",
        },
        timeout=timeout,
        follow_redirects=True,
    )


def _explain(resp: httpx.Response) -> str:
    """把 new-api 的错误挖出来，不要只甩一个状态码。"""
    try:
        body = resp.json()
    except Exception:
        return "HTTP %d: %s" % (resp.status_code, (resp.text or "")[:400])
    if isinstance(body, dict):
        err = body.get("error")
        if isinstance(err, dict):
            msg = err.get("message") or err.get("type") or ""
            code = err.get("code")
            return "HTTP %d: %s%s" % (resp.status_code, msg, (" (code=%s)" % code) if code else "")
        if isinstance(err, str):
            return "HTTP %d: %s" % (resp.status_code, err)
        if body.get("message"):
            return "HTTP %d: %s" % (resp.status_code, body["message"])
    return "HTTP %d: %s" % (resp.status_code, str(body)[:400])


async def probe() -> dict:
    """连通性自检：打 /v1/models，顺便把已启用的模型列表拿回来。"""
    async with _client(20.0) as c:
        try:
            r = await c.get("/v1/models")
        except httpx.HTTPError as e:
            raise NewAPIError("连不上 new-api：%s" % e)
        if r.status_code != 200:
            raise NewAPIError(_explain(r))
        data = r.json()
    ids = []
    if isinstance(data, dict) and isinstance(data.get("data"), list):
        ids = [m.get("id") for m in data["data"] if isinstance(m, dict) and m.get("id")]
    return {"ok": True, "count": len(ids), "models": sorted(ids)}


async def submit(payload: dict) -> dict:
    async with _client(120.0) as c:
        try:
            r = await c.post("/v1/video/generations", json=payload)
        except httpx.HTTPError as e:
            raise NewAPIError("提交任务失败：%s" % e)
        if r.status_code >= 400:
            raise NewAPIError(_explain(r))
        body = r.json()
    task_id = body.get("task_id") or body.get("id")
    if not task_id:
        raise NewAPIError("new-api 没返回 task_id，原始响应：%s" % str(body)[:400])
    return {"task_id": str(task_id), "status": body.get("status") or "submitted", "raw": body}


async def fetch(task_id: str) -> dict:
    """查询任务。new-api 把任务详情包在 data 里，上游原始返回再包一层 data.data。"""
    async with _client(60.0) as c:
        try:
            r = await c.get("/v1/video/generations/" + task_id)
        except httpx.HTTPError as e:
            raise NewAPIError("查询任务失败：%s" % e)
        if r.status_code >= 400:
            raise NewAPIError(_explain(r))
        body = r.json()

    task = body.get("data") if isinstance(body.get("data"), dict) else body
    upstream = task.get("data")
    if isinstance(upstream, str):
        try:
            upstream = json.loads(upstream)
        except ValueError:
            upstream = {}
    if not isinstance(upstream, dict):
        upstream = {}

    # SUCCESS / FAILURE / IN_PROGRESS / SUBMITTED / QUEUED …
    status = (task.get("status") or upstream.get("status") or "").lower()

    url = task.get("result_url") or upstream.get("video_url") or ""
    if not url:
        content = upstream.get("content")
        if isinstance(content, dict):
            url = content.get("video_url") or content.get("url") or ""

    error = task.get("fail_reason") or ""
    if not error:
        err = upstream.get("error")
        if isinstance(err, dict) and (err.get("message") or err.get("code")):
            error = "%s (code=%s)" % (err.get("message") or "", err.get("code") or "")
        elif isinstance(err, str):
            error = err

    return {
        "status": status,
        "url": url,
        "format": upstream.get("output_format") or "mp4",
        "metadata": {"progress": task.get("progress") or "", "upstream_id": upstream.get("id") or ""},
        "error": error,
        "raw": body,
    }


async def download(url: str, dest: Path) -> None:
    """成片存到本地：方舟给的是带签名的 TOS 直链，24 小时就过期。

    签名直链不能再带 Authorization 头，只有 new-api 自己的地址才带令牌。
    """
    cfg = config.load()
    headers = {}
    if cfg["base_url"] and url.startswith(cfg["base_url"].rstrip("/") + "/"):
        headers["Authorization"] = "Bearer " + cfg["api_key"]

    tmp = dest.with_name(dest.name + ".part")
    try:
        async with httpx.AsyncClient(timeout=httpx.Timeout(300.0, connect=20.0),
                                     follow_redirects=True) as c:
            async with c.stream("GET", url, headers=headers) as r:
                if r.status_code >= 400:
                    raise NewAPIError("下载视频失败：HTTP %d" % r.status_code)
                with open(tmp, "wb") as f:
                    async for chunk in r.aiter_bytes(1 << 16):
                        f.write(chunk)
        if tmp.stat().st_size == 0:
            raise NewAPIError("下载视频失败：文件为空")
        tmp.replace(dest)
    finally:
        tmp.unlink(missing_ok=True)

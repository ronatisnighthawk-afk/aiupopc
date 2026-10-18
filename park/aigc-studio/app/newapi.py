"""Token 平台（new-api）客户端：视频任务与文本模型，都用当前用户自己的令牌，扣他自己的余额。

视频统一走 new-api 的 openai_video 协议：
  POST /v1/video/generations         -> {task_id, status}
  GET  /v1/video/generations/{id}    -> 任务详情，上游（火山方舟）原始返回在 data.data
"""
import json
import time
from pathlib import Path

import httpx

from . import config


class NewAPIError(Exception):
    pass


def _client(key: str, timeout: float = 60.0) -> httpx.AsyncClient:
    if not key:
        raise NewAPIError("你的 AI 账号还没开通，请重新登录后再试")
    return httpx.AsyncClient(
        base_url=config.NEWAPI_BASE_URL,
        headers={"Authorization": "Bearer " + key, "Content-Type": "application/json", "Accept": "application/json"},
        timeout=timeout,
        follow_redirects=True,
    )


def _friendly(message: str) -> str:
    """把常见的上游错误翻译成用户看得懂的话。"""
    text = message or ""
    lower = text.lower()
    if "额度" in text and ("不足" in text or "用尽" in text) or "insufficient" in lower or "quota" in lower and "not enough" in lower:
        return "余额不足：请在社区门户领取模型券或联系运营充值"
    if "sensitive" in lower or "risk" in lower or "审核" in text or "违规" in text:
        return "内容未通过安全审核，请调整提示词或素材后重试"
    if "no available channel" in lower or "无可用渠道" in text:
        return "该模型暂不可用，请换一个模型试试"
    return text


def _explain(resp: httpx.Response) -> str:
    try:
        body = resp.json()
    except ValueError:
        return "HTTP %d：%s" % (resp.status_code, (resp.text or "")[:300])
    msg = ""
    if isinstance(body, dict):
        err = body.get("error")
        if isinstance(err, dict):
            msg = err.get("message") or err.get("type") or ""
        elif isinstance(err, str):
            msg = err
        msg = msg or body.get("message") or ""
    return _friendly(msg) or "HTTP %d" % resp.status_code


# ------------------------------------------------------------------ 视频

async def submit(key: str, payload: dict) -> str:
    async with _client(key, 120.0) as c:
        try:
            r = await c.post("/v1/video/generations", json=payload)
        except httpx.HTTPError as e:
            raise NewAPIError("提交任务失败：%s" % e)
        if r.status_code >= 400:
            raise NewAPIError(_explain(r))
        body = r.json()
    task_id = body.get("task_id") or body.get("id")
    if not task_id:
        raise NewAPIError("Token 平台没有返回任务编号")
    return str(task_id)


async def fetch(key: str, task_id: str) -> dict:
    async with _client(key, 60.0) as c:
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

    status = (task.get("status") or upstream.get("status") or "").lower()
    content = upstream.get("content") if isinstance(upstream.get("content"), dict) else {}
    url = task.get("result_url") or content.get("video_url") or upstream.get("video_url") or ""
    last_frame = content.get("last_frame_url") or ""

    error = task.get("fail_reason") or ""
    if not error:
        err = upstream.get("error")
        if isinstance(err, dict):
            error = err.get("message") or err.get("code") or ""
        elif isinstance(err, str):
            error = err

    if status in ("success", "succeeded", "completed"):
        status = "succeeded"
    elif status in ("failure", "failed", "fail", "error", "cancelled", "canceled", "expired"):
        status = "failed"
    elif status in ("in_progress", "running", "processing"):
        status = "running"
    else:
        status = "queued"
    return {
        "status": status,
        "progress": str(task.get("progress") or ""),
        "url": url,
        "last_frame_url": last_frame,
        "error": _friendly(error),
    }


async def download(url: str, dest: Path) -> None:
    """上游给的是 24 小时过期的签名直链，成片要马上落到本地。签名直链不能再带 Authorization 头。"""
    tmp = dest.with_name(dest.name + ".part")
    try:
        async with httpx.AsyncClient(timeout=httpx.Timeout(300.0, connect=20.0), follow_redirects=True) as c:
            async with c.stream("GET", url) as r:
                if r.status_code >= 400:
                    raise NewAPIError("下载失败：HTTP %d" % r.status_code)
                with open(tmp, "wb") as f:
                    async for chunk in r.aiter_bytes(1 << 16):
                        f.write(chunk)
        if tmp.stat().st_size == 0:
            raise NewAPIError("下载失败：文件为空")
        tmp.replace(dest)
    finally:
        tmp.unlink(missing_ok=True)


# ------------------------------------------------------------------ 模型列表（按令牌缓存 5 分钟）

_models_cache: dict = {}


async def available_models(key: str) -> set:
    hit = _models_cache.get(key)
    if hit and time.time() - hit[0] < 300:
        return hit[1]
    async with _client(key, 20.0) as c:
        try:
            r = await c.get("/v1/models")
        except httpx.HTTPError as e:
            raise NewAPIError("连接 Token 平台失败：%s" % e)
        if r.status_code >= 400:
            raise NewAPIError(_explain(r))
        data = r.json()
    ids = {m.get("id") for m in (data.get("data") or []) if isinstance(m, dict) and m.get("id")}
    _models_cache[key] = (time.time(), ids)
    return ids


# ------------------------------------------------------------------ 文本模型

async def chat(key: str, messages: list, *, temperature: float = 0.7, max_tokens: int = 1200) -> str:
    """按 CHAT_MODELS 的顺序尝试，哪个可用就用哪个。"""
    last_error = "没有可用的文本模型"
    async with _client(key, 90.0) as c:
        for model in config.CHAT_MODELS:
            try:
                r = await c.post("/v1/chat/completions", json={
                    "model": model, "messages": messages, "temperature": temperature,
                    "max_tokens": max_tokens, "stream": False,
                })
            except httpx.HTTPError as e:
                last_error = "连接 Token 平台失败：%s" % e
                continue
            if r.status_code >= 400:
                last_error = _explain(r)
                if "余额不足" in last_error:
                    break
                continue
            try:
                return r.json()["choices"][0]["message"]["content"] or ""
            except (KeyError, IndexError, ValueError):
                last_error = "文本模型返回格式异常"
    raise NewAPIError(last_error)

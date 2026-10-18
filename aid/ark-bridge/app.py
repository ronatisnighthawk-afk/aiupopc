"""火山方舟兼容层：让 AI 短剧工坊（AID Studio）的模型调用统一经过 AIupOPC Token 超市（new-api）。

AID 把这里当作火山方舟、通义（DashScope 兼容模式）、DeepSeek 的接口地址来调用；这里把请求换成
Token 超市的统一接口转发出去，用量和计费都记在 Token 超市里（AID 用的是 Token 超市里单独开的账号）。

  视频  POST /api/v3/contents/generations/tasks        -> POST /v1/video/generations
        GET  /api/v3/contents/generations/tasks/{id}   -> GET  /v1/video/generations/{id}，交回方舟原始任务结果
  图片  POST /api/v3/images/generations                -> POST /v1/images/generations
  文本  POST /api/v3/chat/completions                  -> POST /v1/chat/completions（支持流式）
        POST /compatible-mode/v1/...、/v1/...           -> POST /v1/...

鉴权头原样转发：AID 里填的「密钥」就是 Token 超市的令牌。
"""
import json
import logging
import os

import httpx
from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse, Response, StreamingResponse

NEWAPI = os.getenv("NEWAPI_BASE_URL", "http://newapi:3000").rstrip("/")

log = logging.getLogger("ark-bridge")
logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s: %(message)s")

app = FastAPI(docs_url=None, redoc_url=None, openapi_url=None)
client = httpx.AsyncClient(timeout=httpx.Timeout(300.0, connect=10.0))

# new-api 的任务状态 -> 方舟的任务状态
STATUS = {
    "SUCCESS": "succeeded",
    "FAILURE": "failed",
    "IN_PROGRESS": "running",
    "QUEUED": "queued",
    "SUBMITTED": "queued",
    "NOT_START": "queued",
}


def _auth(request: Request) -> dict:
    value = request.headers.get("authorization", "")
    return {"Authorization": value} if value else {}


def _ark_error(status: int, message: str, code: str = "UpstreamError") -> JSONResponse:
    return JSONResponse({"error": {"code": code, "message": message}}, status_code=status)


def _upstream_error(resp: httpx.Response) -> JSONResponse:
    """把 Token 超市的错误转成方舟的错误格式（余额不足、模型不可用等原样带上说明）"""
    message = ""
    try:
        body = resp.json()
        err = body.get("error") if isinstance(body, dict) else None
        if isinstance(err, dict):
            message = err.get("message") or err.get("code") or ""
        elif isinstance(err, str):
            message = err
        message = message or (body.get("message") if isinstance(body, dict) else "") or ""
    except ValueError:
        message = (resp.text or "")[:300]
    return _ark_error(resp.status_code, message or "Token 超市返回 HTTP %d" % resp.status_code)


# ------------------------------------------------------------------ 视频

@app.post("/api/v3/contents/generations/tasks")
async def submit_video(request: Request):
    body = await request.json()
    content = body.get("content") or []
    prompt = " ".join(str(c.get("text") or "") for c in content if c.get("type") == "text").strip()
    media = [c for c in content if c.get("type") != "text"]
    # 方舟请求里除 model、content 外的参数（分辨率、比例、时长、音频、尾帧……）放进 metadata，
    # new-api 的豆包插件会把 metadata 原样合并进发给方舟的请求体
    metadata = {k: v for k, v in body.items() if k not in ("model", "content")}
    if media:
        metadata["content"] = media
    payload = {"model": body.get("model"), "prompt": prompt, "metadata": metadata}
    duration = body.get("duration")
    if isinstance(duration, int) and duration > 0:
        # 让 Token 超市按实际时长预估扣费
        payload["seconds"] = str(duration)
    try:
        resp = await client.post(NEWAPI + "/v1/video/generations", json=payload, headers=_auth(request))
    except httpx.HTTPError as e:
        return _ark_error(502, "连接 Token 超市失败：%s" % e)
    if resp.status_code >= 400:
        return _upstream_error(resp)
    data = resp.json()
    task_id = data.get("task_id") or data.get("id")
    if not task_id:
        return _ark_error(502, "Token 超市没有返回任务编号")
    log.info("video submitted model=%s task=%s", body.get("model"), task_id)
    return {"id": task_id}


@app.get("/api/v3/contents/generations/tasks/{task_id}")
async def query_video(task_id: str, request: Request):
    try:
        resp = await client.get(NEWAPI + "/v1/video/generations/" + task_id, headers=_auth(request))
    except httpx.HTTPError as e:
        return _ark_error(502, "连接 Token 超市失败：%s" % e)
    if resp.status_code >= 400:
        return _upstream_error(resp)
    body = resp.json()
    task = body.get("data") if isinstance(body.get("data"), dict) else body
    upstream = task.get("data")
    if isinstance(upstream, str):
        try:
            upstream = json.loads(upstream)
        except ValueError:
            upstream = None
    if isinstance(upstream, dict) and upstream.get("status"):
        # Token 超市保存了方舟的原始任务结果：原样交回（只把任务编号换成 AID 认识的那个）
        out = dict(upstream)
        out["id"] = task_id
        return out
    # 还没拿到方舟的结果：按 Token 超市的任务状态拼一个方舟格式
    out = {"id": task_id, "model": task.get("model") or "", "status": STATUS.get(str(task.get("status") or "").upper(), "running")}
    if task.get("result_url"):
        out["content"] = {"video_url": task["result_url"]}
    if task.get("fail_reason"):
        out["error"] = {"code": "UpstreamFailed", "message": task["fail_reason"]}
    return out


@app.delete("/api/v3/contents/generations/tasks/{task_id}")
async def cancel_video(task_id: str):
    return _ark_error(400, "经 Token 超市提交的任务暂不支持取消", "UnsupportedOperation")


# ------------------------------------------------------------------ 文本、图片：转发（支持流式）

async def _forward(request: Request, target_path: str):
    raw = await request.body()
    headers = _auth(request)
    headers["Content-Type"] = request.headers.get("content-type", "application/json")
    upstream_req = client.build_request(request.method, NEWAPI + target_path, content=raw, headers=headers,
                                        params=dict(request.query_params))
    try:
        resp = await client.send(upstream_req, stream=True)
    except httpx.HTTPError as e:
        return _ark_error(502, "连接 Token 超市失败：%s" % e)
    media_type = resp.headers.get("content-type", "application/json")
    if "text/event-stream" in media_type:
        async def relay():
            try:
                async for chunk in resp.aiter_raw():
                    yield chunk
            finally:
                await resp.aclose()
        return StreamingResponse(relay(), status_code=resp.status_code, media_type=media_type)
    content = await resp.aread()
    await resp.aclose()
    return Response(content=content, status_code=resp.status_code, media_type=media_type)


@app.post("/api/v3/chat/completions")
async def ark_chat(request: Request):
    return await _forward(request, "/v1/chat/completions")


@app.post("/api/v3/images/generations")
async def ark_images(request: Request):
    return await _forward(request, "/v1/images/generations")


@app.api_route("/compatible-mode/v1/{path:path}", methods=["GET", "POST"])
async def dashscope_compatible(path: str, request: Request):
    return await _forward(request, "/v1/" + path)


@app.api_route("/v1/{path:path}", methods=["GET", "POST"])
async def openai_compatible(path: str, request: Request):
    return await _forward(request, "/v1/" + path)


@app.get("/healthz")
async def healthz():
    return {"ok": True}

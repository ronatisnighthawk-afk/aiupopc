"""AIupOPC AIGC 创作平台（后端）。

门户统一登录 → 每个用户用自己的 Token 平台令牌生成视频（扣自己的余额，可用模型券抵扣）。
功能：文生视频 / 图生视频 / 首尾帧 / 全能参考、AI 帮写、尾帧续写、分镜创作与合成、我的作品、灵感广场。
"""
import asyncio
import contextlib
import hmac
import logging
import mimetypes
import time
from pathlib import Path
from typing import List, Optional
from urllib.parse import quote

from fastapi import Depends, FastAPI, File, HTTPException, Request, UploadFile
from fastapi.responses import FileResponse, JSONResponse, RedirectResponse
from pydantic import BaseModel, Field

from . import auth, config, llm, media, newapi, portal, presets, store

log = logging.getLogger("studio")
logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s: %(message)s")

STATIC = config.ROOT / "app" / "static"
MAX_ACTIVE_PER_USER = 6
MAX_SHOTS = 12

app = FastAPI(title="AIupOPC AIGC 创作平台", docs_url=None, redoc_url=None, openapi_url=None)
_pollers: dict = {}


# =========================================================================== 输出

def _file_url(name: Optional[str]) -> str:
    return "/files/" + name if name else ""


def _public_job(job: dict, authors: dict = None) -> dict:
    model = presets.BY_ID.get(job["model"]) or {}
    out = {
        "id": job["id"],
        "status": job["status"],
        "progress": job.get("progress") or "",
        "error": job.get("error") or "",
        "model": job["model"],
        "model_label": model.get("label") or job.get("label") or job["model"],
        "mode": job.get("mode") or "t2v",
        "mode_label": presets.MODES.get(job.get("mode") or "t2v", ""),
        "prompt": job.get("prompt") or "",
        "params": job.get("params") or {},
        "inputs": job.get("inputs") or [],
        "video_url": _file_url(job.get("video_file")) or job.get("video_url") or "",
        "poster_url": _file_url(job.get("poster_file")),
        "last_frame_url": _file_url(job.get("last_frame_file")) or job.get("last_frame_url") or "",
        "has_last_frame": bool(job.get("last_frame_file") or job.get("last_frame_url")),
        "width": job.get("width"),
        "height": job.get("height"),
        "duration": job.get("duration"),
        "favorite": bool(job.get("favorite")),
        "published": bool(job.get("published")),
        "review_status": job.get("review_status") or "",
        "review_note": job.get("review_note") or "",
        "publish_target": job.get("publish_target") or "",
        "showroom_status": job.get("showroom_status") or "",
        "hidden": bool(job.get("hidden")),
        "project_id": job.get("project_id"),
        "shot_index": job.get("shot_index"),
        "parent_id": job.get("parent_id"),
        "created_at": job["created_at"],
    }
    if authors is not None:
        # 灵感广场只展示成片和提示词，作者上传的参考素材不公开
        out["author"] = authors.get(job.get("user_id"), "社区成员")
        out["inputs"] = []
        out["last_frame_url"] = ""
    return out


def _public_asset(asset: dict) -> dict:
    return {
        "id": asset["id"],
        "kind": asset["kind"],
        "name": asset.get("name") or "",
        "url": _file_url(asset["file"]),
        "poster_url": _file_url(asset.get("poster")),
        "width": asset.get("width"),
        "height": asset.get("height"),
        "duration": asset.get("duration"),
        "created_at": asset["created_at"],
    }


def _public_user(user: dict) -> dict:
    return {
        "id": user["id"],
        "nickname": user.get("nickname") or user.get("username") or "社区成员",
        "settled": bool(user.get("settled")),
        "admin": bool(user.get("is_admin")),
    }


# =========================================================================== 轮询

async def _download_outputs(job: dict, res: dict) -> dict:
    """成片、尾帧落到本地（上游直链 24 小时过期），并生成封面、读取尺寸时长"""
    fields = {"video_url": res["url"], "last_frame_url": res.get("last_frame_url") or ""}
    if res["url"]:
        name = media.random_name(".mp4")
        try:
            await newapi.download(res["url"], media.path_of(name))
            # 隐式标识写进文件元数据（显式水印由上游在画面上加）
            await asyncio.to_thread(media.add_aigc_label, media.path_of(name), job["id"])
            fields["video_file"] = name
            info = await asyncio.to_thread(media.probe, media.path_of(name))
            fields.update(width=info["width"], height=info["height"], duration=round(info["duration"], 2))
            poster = media.random_name(".jpg")
            if await asyncio.to_thread(media.make_poster, media.path_of(name), media.path_of(poster)):
                fields["poster_file"] = poster
        except Exception as e:
            log.warning("job %s 成片下载失败（保留直链）：%s", job["id"], e)
    if res.get("last_frame_url"):
        name = media.random_name(".png")
        try:
            await newapi.download(res["last_frame_url"], media.path_of(name))
            fields["last_frame_file"] = name
        except Exception as e:
            log.warning("job %s 尾帧下载失败：%s", job["id"], e)
    return fields


async def _poll(job_id: str) -> None:
    deadline = time.time() + config.TASK_TIMEOUT
    try:
        while True:
            job = store.get_job(job_id)
            if not job or not job.get("task_id") or job["status"] in store.TERMINAL:
                return
            user = store.get_user(job["user_id"]) if job.get("user_id") else None
            if not user or not user.get("token_key"):
                store.update_job(job_id, status="failed", error="账号信息缺失，无法查询任务")
                return
            if time.time() > deadline:
                store.update_job(job_id, status="failed", error="等待超时，请稍后在作品里点「刷新状态」")
                return
            try:
                res = await newapi.fetch(user["token_key"], job["task_id"])
            except newapi.NewAPIError as e:
                log.warning("job %s 查询失败：%s", job_id, e)
                await asyncio.sleep(config.POLL_INTERVAL * 2)
                continue
            if res["status"] == "succeeded":
                fields = await _download_outputs(job, res)
                store.update_job(job_id, status="succeeded", progress="100%", error="", **fields)
                await _after_shot(store.get_job(job_id))
                return
            if res["status"] == "failed":
                store.update_job(job_id, status="failed", error=res["error"] or "生成失败")
                await _after_shot(store.get_job(job_id))
                return
            if res["status"] != job["status"] or res["progress"] != (job.get("progress") or ""):
                store.update_job(job_id, status=res["status"], progress=res["progress"])
            await asyncio.sleep(config.POLL_INTERVAL)
    except asyncio.CancelledError:
        raise
    except Exception as e:
        log.exception("job %s 轮询异常", job_id)
        store.update_job(job_id, status="failed", error="查询异常：%s" % e)
    finally:
        _pollers.pop(job_id, None)


def _watch(job_id: str) -> None:
    if job_id not in _pollers:
        _pollers[job_id] = asyncio.create_task(_poll(job_id))


@app.on_event("startup")
async def _startup() -> None:
    store.init()
    jobs = store.unfinished_jobs()
    for job in jobs:
        _watch(job["id"])
    retry = store.showroom_failed()
    for job in retry:
        _sync_later(job["id"])
    log.info("AIGC 创作平台已启动 | Token 平台=%s | 恢复 %d 个进行中的任务 | 重试 %d 个展厅同步",
             config.NEWAPI_BASE_URL, len(jobs), len(retry))


@app.on_event("shutdown")
async def _shutdown() -> None:
    for task in list(_pollers.values()):
        task.cancel()
        with contextlib.suppress(Exception):
            await task


# =========================================================================== 登录

def _safe_next(next_url: str) -> str:
    return next_url if next_url.startswith("/") and not next_url.startswith("//") else "/"


def _portal_url(edition: str) -> str:
    return (config.PORTALS.get(edition) or {}).get("portal_url", "")


@app.get("/auth/login")
async def login(request: Request, next: str = "/"):
    # 去当前访问地址对应的门户登录（park-studio → 园区/政府版门户，edu-studio → 校园版门户）
    portal_url = _portal_url(auth.edition_of(request))
    if not portal_url:
        return RedirectResponse("/?login_error=" + quote("单点登录未配置"), status_code=302)
    target = "%s/sso?target=studio&next=%s" % (portal_url, quote(_safe_next(next), safe=""))
    return RedirectResponse(target, status_code=302)


@app.get("/auth/callback")
async def callback(request: Request, ticket: str = "", next: str = "/"):
    if not ticket:
        return RedirectResponse("/", status_code=302)
    edition = auth.edition_of(request)
    try:
        info = await portal.exchange(edition, ticket)
    except portal.PortalError as e:
        return RedirectResponse("/?login_error=" + quote(str(e)), status_code=302)
    user = store.upsert_user(info, edition)
    resp = RedirectResponse(_safe_next(next), status_code=302)
    resp.set_cookie(config.SESSION_COOKIE, auth.issue(user["id"]), max_age=config.SESSION_DAYS * 86400,
                    httponly=True, secure=config.PUBLIC_URL.startswith("https://"), samesite="lax", path="/")
    return resp


@app.post("/api/logout")
async def logout():
    resp = JSONResponse({"ok": True})
    resp.delete_cookie(config.SESSION_COOKIE, path="/")
    return resp


@app.get("/api/me")
async def me(request: Request, user: dict = Depends(auth.current_user)):
    out = _public_user(user)
    try:
        out["balance"] = await portal.balance(user["edition"], user["portal_user_id"])
    except portal.PortalError as e:
        out["balance"] = None
        out["balance_error"] = str(e)
    out["counts"] = store.count_jobs(user["id"])
    if user.get("is_admin"):
        out["pending_reviews"] = store.count_pending_reviews()
    # 界面文案和「返回门户」按当前访问的入口（统一认证的用户可以从任一入口进来）
    edition = auth.edition_of(request) if store.is_unified(user["id"]) else user["edition"]
    out["portal_url"] = _portal_url(edition)
    out["edition"] = edition
    return out


@app.get("/api/usage")
async def usage(page: int = 1, user: dict = Depends(auth.current_user)):
    try:
        return {"rows": await portal.logs(user["edition"], user["portal_user_id"], page, 20)}
    except portal.PortalError as e:
        raise HTTPException(502, str(e))


@app.get("/api/site")
async def site(request: Request):
    edition = auth.edition_of(request)
    return {"portal_url": _portal_url(edition), "edition": edition}


# =========================================================================== 模型

@app.get("/api/models")
async def models(request: Request):
    user = auth.optional_user(request)
    available = None
    if user and user.get("token_key"):
        with contextlib.suppress(newapi.NewAPIError):
            available = await newapi.available_models(user["token_key"])
    return {
        "models": presets.catalog(available),
        "ratios": presets.RATIOS,
        "modes": [{"value": k, "label": v} for k, v in presets.MODES.items()],
        "limits": presets.LIMITS,
    }


# =========================================================================== 素材

@app.post("/api/assets")
async def upload_asset(file: UploadFile = File(...), user: dict = Depends(auth.current_user)):
    mime = file.content_type or mimetypes.guess_type(file.filename or "")[0] or ""
    kind = media.kind_of(file.filename or "", mime)
    if not kind:
        raise HTTPException(400, "只支持图片（JPG/PNG/WEBP）、视频（MP4/MOV）和音频（MP3/WAV/M4A）")
    raw = await file.read()
    ext = Path(file.filename or "").suffix.lower()
    try:
        if kind == "image":
            info = await asyncio.to_thread(media.save_image, raw, mime)
        elif kind == "video":
            info = await asyncio.to_thread(media.save_video, raw, ext)
        else:
            info = await asyncio.to_thread(media.save_audio, raw, ext)
    except media.MediaError as e:
        raise HTTPException(400, str(e))
    asset = store.create_asset(
        user_id=user["id"], kind=kind, file=info["file"], poster=info.get("poster"),
        name=(file.filename or "")[:120], mime=info.get("mime") or mime, size=len(raw),
        width=info.get("width"), height=info.get("height"), duration=info.get("duration"),
    )
    return _public_asset(asset)


@app.get("/api/assets")
async def list_assets(kind: str = "", user: dict = Depends(auth.current_user)):
    return {"assets": [_public_asset(a) for a in store.list_assets(user["id"], kind)]}


@app.delete("/api/assets/{asset_id}")
async def delete_asset(asset_id: str, user: dict = Depends(auth.current_user)):
    asset = store.get_asset(asset_id)
    if not asset or asset["user_id"] != user["id"]:
        raise HTTPException(404, "素材不存在")
    store.delete_asset(asset_id, user["id"])
    media.delete_files(asset["file"], asset.get("poster"))
    return {"ok": True}


# =========================================================================== 生成

class GenerateBody(BaseModel):
    model: str
    mode: str = "t2v"
    prompt: str = ""
    ratio: str = "adaptive"
    resolution: str = ""
    duration: int = 5
    seed: Optional[str] = None
    audio: bool = True
    watermark: bool = True  # 已不可关闭：上游请求一律带 AI 生成水印（见 presets.build_payload）
    count: int = Field(1, ge=1, le=4)
    first_frame: Optional[str] = None          # 素材 ID
    last_frame: Optional[str] = None
    first_frame_job: Optional[str] = None      # 用这个作品的尾帧作首帧（续写）
    reference_images: List[str] = []
    reference_videos: List[str] = []
    reference_audios: List[str] = []
    project_id: Optional[str] = None
    shot_index: Optional[int] = None


def _asset_for(user: dict, asset_id: str, kind: str) -> dict:
    asset = store.get_asset(asset_id)
    if not asset or asset["user_id"] != user["id"] or asset["kind"] != kind:
        raise HTTPException(400, "素材不存在或类型不对，请重新选择")
    return asset


def _resolve_media(user: dict, body: GenerateBody):
    """把素材 ID 换成上游可以拉取的公网地址，同时记下展示用的输入信息"""
    media_urls = {"reference_image": [], "reference_video": [], "reference_audio": []}
    inputs = []

    def add_frame(role: str, asset_id: Optional[str]):
        if not asset_id:
            return
        asset = _asset_for(user, asset_id, "image")
        media_urls[role] = media.public_url(asset["file"])
        inputs.append({"role": role, "kind": "image", "url": _file_url(asset["file"]), "asset_id": asset["id"]})

    if body.first_frame_job:
        parent = store.get_job(body.first_frame_job)
        if not parent or parent["user_id"] != user["id"] or not parent.get("last_frame_file"):
            raise HTTPException(400, "这个作品没有可用的尾帧，无法续写")
        media_urls["first_frame"] = media.public_url(parent["last_frame_file"])
        inputs.append({"role": "first_frame", "kind": "image", "url": _file_url(parent["last_frame_file"]),
                       "from_job": parent["id"]})
    else:
        add_frame("first_frame", body.first_frame)
    add_frame("last_frame", body.last_frame)
    for role, ids, kind in (("reference_image", body.reference_images, "image"),
                            ("reference_video", body.reference_videos, "video"),
                            ("reference_audio", body.reference_audios, "audio")):
        for asset_id in ids:
            asset = _asset_for(user, asset_id, kind)
            media_urls[role].append(media.public_url(asset["file"]))
            inputs.append({"role": role, "kind": kind, "url": _file_url(asset["file"]),
                           "poster": _file_url(asset.get("poster")), "asset_id": asset["id"]})
    return media_urls, inputs


async def _submit_job(user: dict, body: GenerateBody, payload: dict, inputs: list, parent_id: Optional[str] = None) -> dict:
    model = presets.BY_ID[body.model]
    params = {"ratio": payload["metadata"].get("ratio"), "resolution": payload["metadata"].get("resolution"),
              "duration": body.duration, "audio": body.audio, "watermark": True,
              "seed": body.seed or ""}
    job = store.create_job(
        user_id=user["id"], model=body.model, label=model["label"], mode=body.mode, prompt=body.prompt.strip(),
        params=params, inputs=inputs, parent_id=parent_id, project_id=body.project_id, shot_index=body.shot_index,
    )
    try:
        task_id = await newapi.submit(user["token_key"], payload)
    except newapi.NewAPIError as e:
        store.update_job(job["id"], status="failed", error=str(e))
        return store.get_job(job["id"])
    store.update_job(job["id"], task_id=task_id, status="queued")
    _watch(job["id"])
    return store.get_job(job["id"])


@app.post("/api/generate")
async def generate(body: GenerateBody, user: dict = Depends(auth.current_user)):
    if body.model not in presets.BY_ID:
        raise HTTPException(400, "请选择模型")
    if not user.get("token_key"):
        raise HTTPException(400, "你的 AI 账号还没开通，请退出后重新登录")
    active = store.count_jobs(user["id"])
    running = sum(n for s, n in active.items() if s not in ("succeeded", "failed", "total"))
    if body.project_id is None and running + body.count > MAX_ACTIVE_PER_USER:
        raise HTTPException(429, "同时进行中的任务最多 %d 个，请等前面的完成" % MAX_ACTIVE_PER_USER)

    media_urls, inputs = _resolve_media(user, body)
    form = body.model_dump()
    try:
        payload = presets.build_payload(body.model, body.mode, form, media_urls)
    except ValueError as e:
        raise HTTPException(400, str(e))

    jobs = []
    for _ in range(body.count):
        jobs.append(await _submit_job(user, body, payload, inputs, parent_id=body.first_frame_job))
    failed = [j for j in jobs if j["status"] == "failed"]
    if failed and len(failed) == len(jobs):
        raise HTTPException(502, failed[0].get("error") or "提交失败")
    return {"jobs": [_public_job(j) for j in jobs]}


# =========================================================================== 作品

def _own_job(job_id: str, user: dict) -> dict:
    job = store.get_job(job_id)
    if not job or job["user_id"] != user["id"]:
        raise HTTPException(404, "作品不存在")
    return job


@app.get("/api/jobs")
async def list_jobs(status: str = "", favorite: bool = False, published: bool = False, keyword: str = "",
                    project_id: str = "", limit: int = 60, offset: int = 0,
                    user: dict = Depends(auth.current_user)):
    jobs = store.list_jobs(user["id"], status=status, favorite=favorite, published=published,
                           project_id=project_id, keyword=keyword.strip(), limit=min(max(limit, 1), 200),
                           offset=max(offset, 0))
    return {"jobs": [_public_job(j) for j in jobs], "counts": store.count_jobs(user["id"])}


@app.get("/api/jobs/{job_id}")
async def get_job(job_id: str, user: dict = Depends(auth.current_user)):
    return _public_job(_own_job(job_id, user))


@app.delete("/api/jobs/{job_id}")
async def delete_job(job_id: str, user: dict = Depends(auth.current_user)):
    job = _own_job(job_id, user)
    task = _pollers.pop(job_id, None)
    if task:
        task.cancel()
    if job.get("showroom_status") in ("synced", "failed") and job.get("publish_target"):
        await _sync_showroom(job, "withdraw", "作者已删除作品")
    store.delete_job(job_id)
    media.delete_files(job.get("video_file"), job.get("poster_file"), job.get("last_frame_file"))
    return {"ok": True}


class FlagBody(BaseModel):
    value: bool


@app.post("/api/jobs/{job_id}/favorite")
async def favorite(job_id: str, body: FlagBody, user: dict = Depends(auth.current_user)):
    _own_job(job_id, user)
    store.update_job(job_id, favorite=1 if body.value else 0)
    return {"ok": True}


class PublishBody(BaseModel):
    value: bool
    target: str = ""  # 发布到哪个门户的作品展厅：park / edu（ai-studio 的用户自己选，park-studio、edu-studio 就是所在门户）


SHOWROOMS = {"park": "园区作品展厅", "edu": "校园作品广场"}


def _publish_target(request: Request, user: dict, wanted: str) -> str:
    """作品默认私有；发布到所在门户的展厅：park-studio → 园区，edu-studio → 校园，ai-studio 的用户选一个"""
    if not store.is_unified(user["id"]):
        # 没有统一认证的老账号只属于一个门户
        return user.get("edition") if user.get("edition") in SHOWROOMS else ""
    edition = auth.edition_of(request)
    if edition in SHOWROOMS:
        return edition
    return wanted if wanted in SHOWROOMS else ""


def _author_ref(user: dict) -> dict:
    """门户里认作者用的身份：统一认证的用户给平台用户ID，老账号给门户用户ID"""
    if store.is_unified(user["id"]):
        return {"platformUserId": user["id"].split(":", 1)[1]}
    return {"userId": str(user.get("portal_user_id") or "")}


@app.post("/api/jobs/{job_id}/publish")
async def publish(job_id: str, body: PublishBody, request: Request, user: dict = Depends(auth.current_user)):
    """发布到所在门户的作品展厅：先经管理员审核，通过后公开（同时出现在灵感广场）；管理员自己发布的直接通过"""
    job = _own_job(job_id, user)
    if not body.value:
        store.update_job(job_id, published=0, published_at=None, review_status="", review_note="")
        if job.get("showroom_status") in ("synced", "failed"):
            _sync_later(job_id, "withdraw", "作者已撤回发布")
        return {"ok": True, "review_status": ""}
    if job["status"] != "succeeded":
        raise HTTPException(400, "只有生成成功的作品可以发布")
    target = _publish_target(request, user, body.target.strip())
    if not target:
        raise HTTPException(400, "请选择发布到园区作品展厅还是校园作品广场")
    if target not in config.PORTALS:
        raise HTTPException(400, "%s暂未接通" % SHOWROOMS[target])
    try:
        found = await portal.member(target, _author_ref(user))
    except portal.PortalError as e:
        raise HTTPException(502, "%s暂时无法访问：%s" % (SHOWROOMS[target], e))
    if not (found or {}).get("member"):
        site = config.PORTALS[target]["portal_url"]
        raise HTTPException(400, "你还没有加入这个社区：先用同一个账号登录一次 %s，再发布到%s" % (site, SHOWROOMS[target]))
    now = time.time()
    auto = bool(user.get("is_admin"))
    store.update_job(job_id, published=1, published_at=now, review_status="approved" if auto else "pending",
                     review_note="", reviewed_at=now if auto else None, reviewed_by=user["id"] if auto else None,
                     publish_target=target)
    if auto:
        _sync_later(job_id)
    return {"ok": True, "review_status": "approved" if auto else "pending", "publish_target": target}


@app.post("/api/jobs/{job_id}/refresh")
async def refresh(job_id: str, user: dict = Depends(auth.current_user)):
    """超时或查询失败的任务，重新去上游查一次状态"""
    job = _own_job(job_id, user)
    if not job.get("task_id"):
        raise HTTPException(400, "这个任务当时没有提交成功，请重新生成")
    store.update_job(job_id, status="queued", error="")
    _watch(job_id)
    return {"ok": True}


# =========================================================================== 灵感广场（公开）

@app.get("/api/gallery")
async def gallery(offset: int = 0, limit: int = 40, mode: str = ""):
    jobs = store.gallery(min(max(limit, 1), 100), max(offset, 0), mode)
    authors = store.nicknames(j["user_id"] for j in jobs)
    return {"jobs": [_public_job(j, authors) for j in jobs]}


@app.get("/api/gallery/{job_id}")
async def gallery_item(job_id: str):
    job = store.get_job(job_id)
    if (not job or not job.get("published") or job.get("hidden") or job["status"] != "succeeded"
            or job.get("review_status") != "approved"):
        raise HTTPException(404, "作品不存在或已下架")
    return _public_job(job, store.nicknames([job["user_id"]]))


@app.get("/api/admin/reviews")
async def admin_reviews(status: str = "pending", user: dict = Depends(auth.admin_user)):
    """发布审核列表：待审核 / 已通过 / 未通过"""
    if status not in ("pending", "approved", "rejected"):
        status = "pending"
    jobs = store.review_queue(status)
    authors = store.nicknames(j["user_id"] for j in jobs)
    editions = {uid: (store.get_user(uid) or {}).get("edition") for uid in {j.get("user_id") for j in jobs} if store.is_unified(uid)}
    out = []
    for job in jobs:
        item = _public_job(job)
        item["author"] = authors.get(job.get("user_id"), "社区成员")
        prefix = (job.get("user_id") or "").split(":")[0]
        # 统一认证的作者没有版本前缀：按其最近一次登录的入口显示
        item["edition"] = editions.get(job.get("user_id")) if prefix == "u" else prefix
        out.append(item)
    return {"jobs": out, "pending": store.count_pending_reviews()}


class ReviewBody(BaseModel):
    approve: bool
    note: str = ""


@app.post("/api/admin/jobs/{job_id}/review")
async def admin_review(job_id: str, body: ReviewBody, user: dict = Depends(auth.admin_user)):
    job = store.get_job(job_id)
    if not job or not job.get("published"):
        raise HTTPException(404, "作品不存在或作者已撤回发布")
    now = time.time()
    if body.approve:
        store.update_job(job_id, review_status="approved", review_note="", reviewed_at=now, reviewed_by=user["id"])
        # 审核通过：同步进作者所在门户的作品展厅（来源 AIGC，链接到作品页）
        _sync_later(job_id)
    else:
        # 驳回：撤下发布，作者在「我的作品」里能看到原因；之前同步过展厅的跟着下架
        note = body.note.strip()[:200] or "内容不符合社区规范"
        store.update_job(job_id, review_status="rejected", review_note=note, published=0,
                         reviewed_at=now, reviewed_by=user["id"])
        if job.get("showroom_status") in ("synced", "failed"):
            _sync_later(job_id, "withdraw", "平台审核撤下：" + note)
    log.info("review job=%s by=%s approve=%s", job_id, user["id"], body.approve)
    return {"ok": True, "pending": store.count_pending_reviews()}


class HideBody(BaseModel):
    hidden: bool


@app.post("/api/admin/jobs/{job_id}/hide")
async def admin_hide(job_id: str, body: HideBody, user: dict = Depends(auth.admin_user)):
    job = store.get_job(job_id)
    if not job:
        raise HTTPException(404, "作品不存在")
    store.update_job(job_id, hidden=1 if body.hidden else 0)
    if body.hidden and job.get("showroom_status") in ("synced", "failed"):
        _sync_later(job_id, "withdraw", "平台已从灵感广场撤下")
    elif not body.hidden and job.get("published") and job.get("review_status") == "approved":
        _sync_later(job_id)
    return {"ok": True}


@app.post("/api/admin/jobs/{job_id}/showroom-sync")
async def admin_showroom_sync(job_id: str, user: dict = Depends(auth.admin_user)):
    """重新同步进门户作品展厅（上次失败时用）"""
    job = store.get_job(job_id)
    if not job or not job.get("publish_target"):
        raise HTTPException(404, "作品不存在或没有发布到作品展厅")
    ok = await _sync_showroom(job, *_showroom_action(job))
    if not ok:
        raise HTTPException(502, (store.get_job(job_id) or {}).get("showroom_error") or "同步失败")
    return {"ok": True, "showroom_status": store.get_job(job_id).get("showroom_status")}


# =========================================================================== 作品展厅（门户）

def _showroom_action(job: dict) -> tuple:
    """按作品现在的状态决定展厅里该公开还是下架"""
    visible = (job.get("published") and job.get("review_status") == "approved" and not job.get("hidden")
               and job["status"] == "succeeded")
    return ("publish", "") if visible else ("withdraw", "已在 AIGC 创作平台撤回或撤下")


def _sync_later(job_id: str, action: str = "", note: str = "") -> None:
    """后台同步，不让审核、发布等操作等门户；失败记下来，启动时和管理员点「重新同步」时重试"""
    async def run():
        job = store.get_job(job_id)
        if job:
            await _sync_showroom(job, *((action, note) if action else _showroom_action(job)))
    asyncio.create_task(run())


async def _sync_showroom(job: dict, action: str, note: str = "") -> bool:
    target = job.get("publish_target") or ""
    portal_cfg = config.PORTALS.get(target)
    if not portal_cfg:
        return False
    user = store.get_user(job.get("user_id")) or {}
    if not user:
        store.update_job(job["id"], showroom_status="failed", showroom_error="作者账号不存在")
        return False
    base = portal_cfg.get("public_url") or config.PUBLIC_URL
    payload = dict(_author_ref(user), jobId=job["id"], action=action, note=note[:200],
                   prompt=(job.get("prompt") or "")[:1500], modeLabel=presets.MODES.get(job.get("mode") or "t2v", ""),
                   pageUrl="%s/work/%s" % (base, job["id"]),
                   coverUrl=("%s/files/%s" % (base, job["poster_file"])) if job.get("poster_file") else "",
                   mediaUrl=("%s/files/%s" % (base, job["video_file"])) if job.get("video_file") else "")
    try:
        data = await portal.sync_work(target, {k: str(v) for k, v in payload.items()})
    except portal.PortalError as e:
        store.update_job(job["id"], showroom_status="failed", showroom_error=str(e)[:300])
        log.warning("job %s 同步进%s失败：%s", job["id"], SHOWROOMS.get(target, target), e)
        return False
    store.update_job(job["id"], showroom_status="synced" if action == "publish" else "withdrawn", showroom_error="",
                     showroom_work_id=(data or {}).get("workId") or job.get("showroom_work_id"))
    log.info("job %s %s %s", job["id"], "同步进" if action == "publish" else "下架自", SHOWROOMS.get(target, target))
    return True


# =========================================================================== 平台「我的作品」（服务端调用）

@app.get("/api/internal/works")
async def internal_works(request: Request, uid: str = "", limit: int = 60):
    """公共 AI 平台「我的 → 我的作品」：某个统一认证用户的作品（服务端调用，带 AI 平台的单点登录密钥）"""
    secret = (config.PORTALS.get("ai") or {}).get("sso_secret") or ""
    given = request.headers.get("x-sso-secret") or ""
    if not secret or not hmac.compare_digest(secret, given):
        raise HTTPException(403, "无权调用")
    if not store.is_unified(uid):
        raise HTTPException(400, "只支持统一认证的用户")
    out = []
    for job in store.list_jobs(uid, limit=min(max(limit, 1), 200)):
        item = _public_job(job)
        item["inputs"] = []
        target = job.get("publish_target") or ""
        if job.get("published") and job.get("review_status") == "approved" and not job.get("hidden"):
            base = (config.PORTALS.get(target) or {}).get("public_url") or config.PUBLIC_URL
            item["page_url"] = "%s/work/%s" % (base, job["id"])
        out.append(item)
    return {"jobs": out}


# =========================================================================== AI 帮写

class EnhanceBody(BaseModel):
    prompt: str = ""
    mode: str = "t2v"
    style: str = ""


@app.post("/api/prompt/enhance")
async def enhance(body: EnhanceBody, user: dict = Depends(auth.current_user)):
    try:
        return {"prompt": await llm.enhance(user["token_key"], body.prompt[:1000], body.mode, body.style[:40])}
    except newapi.NewAPIError as e:
        raise HTTPException(502, str(e))


# =========================================================================== 分镜创作

class ProjectBody(BaseModel):
    title: str = "未命名分镜"
    story: str = ""
    style: str = ""
    settings: dict = {}
    shots: List[dict] = []


def _own_project(project_id: str, user: dict) -> dict:
    project = store.get_project(project_id)
    if not project or project["user_id"] != user["id"]:
        raise HTTPException(404, "分镜项目不存在")
    return project


def _clean_settings(raw: dict) -> dict:
    model = raw.get("model") if raw.get("model") in presets.BY_ID else presets.MODELS[1]["id"]
    m = presets.BY_ID[model]
    resolution = raw.get("resolution") if raw.get("resolution") in m["resolutions"] else m["default_resolution"]
    ratio = raw.get("ratio") if raw.get("ratio") in presets.RATIO_VALUES and raw.get("ratio") != "adaptive" else "16:9"
    return {"model": model, "resolution": resolution, "ratio": ratio, "audio": bool(raw.get("audio", True)),
            "chain": bool(raw.get("chain", True)), "running": bool(raw.get("running", False))}


def _clean_shots(raw: list) -> list:
    shots = []
    for item in raw[:MAX_SHOTS]:
        prompt = str(item.get("prompt") or "").strip()[:600]
        try:
            duration = min(max(int(item.get("duration") or 5), presets.MIN_DURATION), presets.MAX_DURATION)
        except (TypeError, ValueError):
            duration = 5
        shots.append({"title": str(item.get("title") or "镜头 %d" % (len(shots) + 1))[:16], "prompt": prompt,
                      "duration": duration, "job_id": item.get("job_id")})
    return shots


def _project_out(project: dict) -> dict:
    jobs = {j["id"]: j for j in store.list_jobs(project["user_id"], project_id=project["id"], limit=200)}
    shots = []
    for shot in project.get("shots") or []:
        job = jobs.get(shot.get("job_id")) if shot.get("job_id") else None
        shots.append(dict(shot, job=_public_job(job) if job else None))
    return {
        "id": project["id"], "title": project.get("title") or "", "story": project.get("story") or "",
        "style": project.get("style") or "", "settings": project.get("settings") or {}, "shots": shots,
        "merged_url": _file_url(project.get("merged_file")), "merge_status": project.get("merge_status") or "",
        "merge_error": project.get("merge_error") or "", "updated_at": project["updated_at"],
    }


@app.get("/api/projects")
async def list_projects(user: dict = Depends(auth.current_user)):
    out = []
    for p in store.list_projects(user["id"]):
        shots = p.get("shots") or []
        out.append({"id": p["id"], "title": p.get("title") or "", "shots": len(shots),
                    "merged_url": _file_url(p.get("merged_file")), "updated_at": p["updated_at"]})
    return {"projects": out}


@app.post("/api/projects")
async def create_project(body: ProjectBody, user: dict = Depends(auth.current_user)):
    project = store.create_project(user_id=user["id"], title=body.title[:40] or "未命名分镜", story=body.story[:4000],
                                   style=body.style[:40], settings=_clean_settings(body.settings),
                                   shots=_clean_shots(body.shots))
    return _project_out(project)


@app.get("/api/projects/{project_id}")
async def get_project(project_id: str, user: dict = Depends(auth.current_user)):
    return _project_out(_own_project(project_id, user))


@app.put("/api/projects/{project_id}")
async def update_project(project_id: str, body: ProjectBody, user: dict = Depends(auth.current_user)):
    project = _own_project(project_id, user)
    settings = _clean_settings(dict(body.settings, running=(project.get("settings") or {}).get("running", False)))
    store.update_project(project_id, title=body.title[:40] or "未命名分镜", story=body.story[:4000],
                         style=body.style[:40], settings=settings, shots=_clean_shots(body.shots))
    return _project_out(store.get_project(project_id))


@app.delete("/api/projects/{project_id}")
async def delete_project(project_id: str, user: dict = Depends(auth.current_user)):
    project = _own_project(project_id, user)
    store.delete_project(project_id, user["id"])
    media.delete_files(project.get("merged_file"))
    return {"ok": True}


class StoryboardBody(BaseModel):
    story: str
    shots: int = Field(6, ge=2, le=MAX_SHOTS)
    style: str = ""


@app.post("/api/projects/{project_id}/storyboard")
async def make_storyboard(project_id: str, body: StoryboardBody, user: dict = Depends(auth.current_user)):
    _own_project(project_id, user)
    if len(body.story.strip()) < 10:
        raise HTTPException(400, "故事至少写 10 个字")
    try:
        shots = await llm.storyboard(user["token_key"], body.story[:4000], body.shots, body.style[:40])
    except newapi.NewAPIError as e:
        raise HTTPException(502, str(e))
    except ValueError as e:
        raise HTTPException(502, str(e))
    store.update_project(project_id, story=body.story[:4000], style=body.style[:40], shots=shots)
    return _project_out(store.get_project(project_id))


async def _submit_shot(user: dict, project: dict, index: int, first_frame_job: Optional[str] = None) -> dict:
    settings = project.get("settings") or {}
    shots = project.get("shots") or []
    shot = shots[index]
    if not shot.get("prompt"):
        raise HTTPException(400, "第 %d 个镜头还没有提示词" % (index + 1))
    body = GenerateBody(model=settings.get("model") or presets.MODELS[1]["id"],
                        mode="i2v" if first_frame_job else "t2v", prompt=shot["prompt"],
                        ratio=settings.get("ratio") or "16:9", resolution=settings.get("resolution") or "",
                        duration=shot.get("duration") or 5, audio=settings.get("audio", True),
                        first_frame_job=first_frame_job, project_id=project["id"], shot_index=index)
    media_urls, inputs = _resolve_media(user, body)
    try:
        payload = presets.build_payload(body.model, body.mode, body.model_dump(), media_urls)
    except ValueError as e:
        raise HTTPException(400, str(e))
    job = await _submit_job(user, body, payload, inputs, parent_id=first_frame_job)
    shots[index] = dict(shot, job_id=job["id"])
    store.update_project(project["id"], shots=shots)
    return job


async def _after_shot(job: Optional[dict]) -> None:
    """分镜串联：上一镜成功后，用它的尾帧作首帧，自动生成下一镜"""
    if not job or not job.get("project_id") or job.get("shot_index") is None:
        return
    project = store.get_project(job["project_id"])
    if not project:
        return
    settings = project.get("settings") or {}
    if not settings.get("running"):
        return
    shots = project.get("shots") or []
    nxt = job["shot_index"] + 1
    if job["status"] != "succeeded" or nxt >= len(shots):
        store.update_project(project["id"], settings=dict(settings, running=False))
        return
    user = store.get_user(job["user_id"])
    try:
        use_frame = job["id"] if settings.get("chain") and job.get("last_frame_file") else None
        await _submit_shot(user, project, nxt, use_frame)
    except HTTPException as e:
        log.warning("分镜 %s 第 %d 镜提交失败：%s", project["id"], nxt + 1, e.detail)
        store.update_project(project["id"], settings=dict(settings, running=False))


@app.post("/api/projects/{project_id}/shots/{index}/generate")
async def generate_shot(project_id: str, index: int, user: dict = Depends(auth.current_user)):
    project = _own_project(project_id, user)
    shots = project.get("shots") or []
    if not 0 <= index < len(shots):
        raise HTTPException(404, "镜头不存在")
    prev_job = None
    settings = project.get("settings") or {}
    if settings.get("chain") and index > 0 and shots[index - 1].get("job_id"):
        prev = store.get_job(shots[index - 1]["job_id"])
        if prev and prev["status"] == "succeeded" and prev.get("last_frame_file"):
            prev_job = prev["id"]
    job = await _submit_shot(user, project, index, prev_job)
    return {"job": _public_job(job), "project": _project_out(store.get_project(project_id))}


@app.post("/api/projects/{project_id}/generate-all")
async def generate_all(project_id: str, user: dict = Depends(auth.current_user)):
    project = _own_project(project_id, user)
    shots = project.get("shots") or []
    if not shots:
        raise HTTPException(400, "请先生成或填写分镜")
    settings = project.get("settings") or {}
    if settings.get("chain"):
        # 串联模式：从第一镜开始，每镜成功后自动用尾帧接下一镜
        store.update_project(project_id, settings=dict(settings, running=True))
        await _submit_shot(user, store.get_project(project_id), 0)
    else:
        for i in range(len(shots)):
            await _submit_shot(user, store.get_project(project_id), i)
    return _project_out(store.get_project(project_id))


@app.post("/api/projects/{project_id}/stop")
async def stop_chain(project_id: str, user: dict = Depends(auth.current_user)):
    project = _own_project(project_id, user)
    store.update_project(project_id, settings=dict(project.get("settings") or {}, running=False))
    return _project_out(store.get_project(project_id))


async def _merge_project(project_id: str, names: list) -> None:
    out = media.random_name(".mp4")
    try:
        await media.merge(names, out)
        old = (store.get_project(project_id) or {}).get("merged_file")
        store.update_project(project_id, merged_file=out, merge_status="done", merge_error="")
        media.delete_files(old)
    except Exception as e:
        log.warning("分镜 %s 合成失败：%s", project_id, e)
        store.update_project(project_id, merge_status="failed", merge_error=str(e)[:300])


@app.post("/api/projects/{project_id}/merge")
async def merge_project(project_id: str, user: dict = Depends(auth.current_user)):
    project = _own_project(project_id, user)
    names = []
    for i, shot in enumerate(project.get("shots") or []):
        job = store.get_job(shot["job_id"]) if shot.get("job_id") else None
        if not job or job["status"] != "succeeded" or not job.get("video_file"):
            raise HTTPException(400, "第 %d 个镜头还没有生成好" % (i + 1))
        names.append(job["video_file"])
    if len(names) < 2:
        raise HTTPException(400, "至少需要两个镜头才能合成")
    store.update_project(project_id, merge_status="merging", merge_error="")
    asyncio.create_task(_merge_project(project_id, names))
    return _project_out(store.get_project(project_id))


# =========================================================================== 文件与页面

@app.get("/files/{name}")
async def files(name: str):
    path = (config.FILES / name).resolve()
    if not str(path).startswith(str(config.FILES.resolve())) or not path.is_file():
        raise HTTPException(404, "文件不存在")
    mime = mimetypes.guess_type(name)[0] or "application/octet-stream"
    return FileResponse(path, media_type=mime, headers={"Cache-Control": "public, max-age=31536000, immutable"})


@app.get("/{full_path:path}")
async def spa(full_path: str):
    """前端是单页应用：静态文件直接返回，其余路径都交给 index.html"""
    if full_path.startswith(("api/", "auth/", "files/")):
        raise HTTPException(404, "接口不存在")
    candidate = (STATIC / full_path).resolve()
    if full_path and str(candidate).startswith(str(STATIC.resolve())) and candidate.is_file():
        headers = {"Cache-Control": "public, max-age=31536000, immutable"} if full_path.startswith("assets/") else {}
        return FileResponse(candidate, headers=headers)
    return FileResponse(STATIC / "index.html", headers={"Cache-Control": "no-cache"})

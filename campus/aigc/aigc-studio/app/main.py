"""AIGC Studio —— 对接 new-api 的视频创作台。

后端只做四件事：翻译表单 -> 提交 new-api -> 轮询任务 -> 落库存档。
"""
import asyncio
import base64
import contextlib
import json
import logging
import mimetypes
import time

from fastapi import FastAPI, File, Form, HTTPException, UploadFile
from fastapi.responses import FileResponse, JSONResponse
from fastapi.staticfiles import StaticFiles

from . import config, newapi, presets, store

log = logging.getLogger("studio")
logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s: %(message)s")

VIDEOS = config.DATA / "videos"
VIDEOS.mkdir(exist_ok=True)
STATIC = config.ROOT / "app" / "static"

MAX_IMAGE_BYTES = 10 * 1024 * 1024
ALLOWED_IMAGE = {"image/png", "image/jpeg", "image/webp", "image/gif", "image/bmp"}

app = FastAPI(title="AIGC Studio", docs_url="/api/docs", openapi_url="/api/openapi.json")

_pollers: dict = {}


# --------------------------------------------------------------------------- 轮询

async def _save_video(job_id: str, url: str, fmt: str) -> str:
    """成片落到本地，返回文件名；下载失败返回空串，先保留直链。"""
    fname = "%s.%s" % (job_id, fmt or "mp4")
    try:
        await newapi.download(url, VIDEOS / fname)
    except Exception as e:
        log.warning("job %s 视频下载失败（保留直链）: %s", job_id, e)
        return ""
    return fname


async def _poll(job_id: str) -> None:
    """盯着一个任务直到终态，把结果写回库。"""
    cfg = config.load()
    interval = float(cfg.get("poll_interval") or 3.0)
    deadline = time.time() + float(cfg.get("task_timeout") or 900)

    try:
        while True:
            job = store.get(job_id)
            if not job or not job.get("task_id"):
                return
            if time.time() > deadline:
                store.update(job_id, status="failed",
                             error="轮询超时（超过 %d 秒仍未完成）" % int(cfg.get("task_timeout") or 900))
                return
            try:
                res = await newapi.fetch(job["task_id"])
            except newapi.NewAPIError as e:
                log.warning("job %s 查询失败: %s", job_id, e)
                await asyncio.sleep(min(interval * 2, 15))
                continue

            status = res["status"] or "running"
            if status in ("succeeded", "success"):
                local = await _save_video(job_id, res["url"], res["format"]) if res["url"] else ""
                store.update(job_id, status="succeeded", video_url=res["url"],
                             local_file=local, meta=res["metadata"], error="")
                return
            if status in ("failed", "failure", "fail", "error", "cancelled", "canceled"):
                store.update(job_id, status="failed",
                             error=res["error"] or "上游返回 %s" % status,
                             meta=res["metadata"])
                return

            if job["status"] != status:
                store.update(job_id, status=status)
            await asyncio.sleep(interval)
    except asyncio.CancelledError:
        raise
    except Exception as e:
        log.exception("job %s 轮询异常", job_id)
        store.update(job_id, status="failed", error="轮询异常: %s" % e)
    finally:
        _pollers.pop(job_id, None)


def _watch(job_id: str) -> None:
    if job_id in _pollers:
        return
    _pollers[job_id] = asyncio.create_task(_poll(job_id))


# --------------------------------------------------------------------------- 生命周期

async def _backfill() -> None:
    """已完成但没存到本地的，趁直链还没过期补存一份。"""
    for job in store.listing(1000, "succeeded"):
        if job.get("local_file") or not job.get("video_url"):
            continue
        local = await _save_video(job["id"], job["video_url"], "mp4")
        if local:
            store.update(job["id"], local_file=local)
            log.info("job %s 已补存视频 %s", job["id"], local)


@app.on_event("startup")
async def _startup() -> None:
    store.init()
    resumed = store.unfinished()
    for job in resumed:
        _watch(job["id"])
    app.state.backfill = asyncio.create_task(_backfill())
    cfg = config.load()
    log.info("AIGC Studio 已启动 | new-api=%s | 恢复 %d 个未完成任务",
             cfg["base_url"] or "(未配置)", len(resumed))


@app.on_event("shutdown")
async def _shutdown() -> None:
    for t in list(_pollers.values()):
        t.cancel()
        with contextlib.suppress(Exception):
            await t


# --------------------------------------------------------------------------- 配置

@app.get("/api/config")
async def get_config():
    cfg = config.load()
    key = cfg["api_key"]
    return {
        "base_url": cfg["base_url"],
        "api_key_set": bool(key),
        "api_key_hint": (key[:6] + "…" + key[-4:]) if len(key) > 12 else ("已设置" if key else ""),
        "poll_interval": cfg["poll_interval"],
        "task_timeout": cfg["task_timeout"],
        "ready": bool(cfg["base_url"] and key),
    }


@app.post("/api/config")
async def set_config(
    base_url: str = Form(""),
    api_key: str = Form(""),
    poll_interval: float = Form(None),
    task_timeout: int = Form(None),
):
    patch = {}
    if base_url.strip():
        u = base_url.strip()
        if not u.startswith(("http://", "https://")):
            u = "https://" + u
        patch["base_url"] = u
    if api_key.strip():
        patch["api_key"] = api_key.strip()
    if poll_interval:
        patch["poll_interval"] = max(1.0, min(float(poll_interval), 30.0))
    if task_timeout:
        patch["task_timeout"] = max(60, min(int(task_timeout), 7200))
    config.save(patch)
    return await get_config()


@app.post("/api/config/test")
async def test_config():
    try:
        res = await newapi.probe()
    except newapi.NewAPIError as e:
        return JSONResponse({"ok": False, "error": str(e)}, status_code=200)

    known = {m["id"] for m in presets.MODELS}
    available = set(res["models"])
    return {
        "ok": True,
        "total_models": res["count"],
        "matched": sorted(known & available),
        "missing": sorted(known - available),
        "all_models": res["models"][:500],
    }


# --------------------------------------------------------------------------- 模型

@app.get("/api/models")
async def get_models():
    return {"catalog": presets.catalog(), "ratios": presets.ASPECT_RATIOS}


# --------------------------------------------------------------------------- 生成

def _collect_images(files, urls_raw: str, vendor: str) -> list:
    images = []
    for u in [x.strip() for x in (urls_raw or "").replace(",", "\n").splitlines()]:
        if not u:
            continue
        if not u.startswith(("http://", "https://")):
            raise HTTPException(400, "参考图直链必须是 http/https：%s" % u[:80])
        images.append({"kind": "url", "value": u, "mime": ""})

    for f in files or []:
        if not f or not f.filename:
            continue
        raw = f.file.read()
        if len(raw) > MAX_IMAGE_BYTES:
            raise HTTPException(400, "参考图 %s 超过 10MB" % f.filename)
        mime = f.content_type or mimetypes.guess_type(f.filename)[0] or "image/png"
        if mime not in ALLOWED_IMAGE:
            raise HTTPException(400, "不支持的图片格式：%s（%s）" % (f.filename, mime))
        images.append({
            "kind": "b64",
            "value": base64.b64encode(raw).decode("ascii"),
            "mime": mime,
        })
    return images


@app.post("/api/generate")
async def generate(
    model: str = Form(...),
    prompt: str = Form(""),
    duration: int = Form(None),
    resolution: str = Form(""),
    ratio: str = Form(""),
    seed: str = Form(""),
    camera_fixed: bool = Form(False),
    watermark: bool = Form(False),
    count: int = Form(1),
    image_urls: str = Form(""),
    images: list[UploadFile] = File(None),
):
    if not config.is_ready():
        raise HTTPException(400, "还没配置 new-api 地址和令牌，先去右上角「设置」")

    m = presets.BY_ID.get(model)
    if not m:
        raise HTTPException(400, "未知模型：%s" % model)

    form = {
        "prompt": prompt, "duration": duration, "resolution": resolution,
        "ratio": ratio, "seed": seed, "camera_fixed": camera_fixed,
        "watermark": watermark,
    }
    imgs = _collect_images(images, image_urls, m["vendor"])

    try:
        payload = presets.build_payload(model, form, imgs)
    except ValueError as e:
        raise HTTPException(400, str(e))

    mode = "first_tail" if len(imgs) > 1 else ("i2v" if imgs else "t2v")
    count = max(1, min(int(count or 1), 4))

    created, errors = [], []
    for _ in range(count):
        job_id = store.create(model, m["vendor"], m["label"], mode, prompt, form, payload)
        try:
            res = await newapi.submit(payload)
        except newapi.NewAPIError as e:
            store.update(job_id, status="failed", error=str(e))
            errors.append(str(e))
            continue
        store.update(job_id, task_id=res["task_id"], status=res["status"] or "running")
        _watch(job_id)
        created.append(job_id)

    if not created:
        raise HTTPException(502, errors[0] if errors else "提交失败")
    return {"job_ids": created, "failed": errors, "mode": mode}


# --------------------------------------------------------------------------- 任务

def _public(job: dict) -> dict:
    out = dict(job)
    if job.get("local_file"):
        out["play_url"] = "/media/" + job["local_file"]
    elif job.get("video_url"):
        out["play_url"] = job["video_url"]
    else:
        out["play_url"] = ""
    return out


@app.get("/api/jobs")
async def list_jobs(limit: int = 200, status: str = ""):
    return {
        "jobs": [_public(j) for j in store.listing(limit, status)],
        "stats": store.stats(),
        "polling": len(_pollers),
    }


@app.get("/api/jobs/{job_id}")
async def get_job(job_id: str):
    job = store.get(job_id)
    if not job:
        raise HTTPException(404, "任务不存在")
    return _public(job)


@app.delete("/api/jobs/{job_id}")
async def delete_job(job_id: str):
    t = _pollers.pop(job_id, None)
    if t:
        t.cancel()
    if not store.delete(job_id):
        raise HTTPException(404, "任务不存在")
    return {"ok": True}


@app.post("/api/jobs/{job_id}/resume")
async def resume_job(job_id: str):
    """失败或卡住的任务，重新盯一次上游状态。"""
    job = store.get(job_id)
    if not job:
        raise HTTPException(404, "任务不存在")
    if not job.get("task_id"):
        raise HTTPException(400, "这个任务当初就没提交成功，请重新生成")
    store.update(job_id, status="running", error="")
    _watch(job_id)
    return {"ok": True}


@app.get("/media/{name}")
async def media(name: str):
    f = (VIDEOS / name).resolve()
    if not str(f).startswith(str(VIDEOS.resolve())) or not f.exists():
        raise HTTPException(404, "文件不存在")
    return FileResponse(f, media_type="video/mp4", filename=name)


app.mount("/", StaticFiles(directory=str(STATIC), html=True), name="static")

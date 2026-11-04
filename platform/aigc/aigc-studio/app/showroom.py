"""作品展厅同步：审核通过后推进门户 portal_work，撤回、驳回、撤下、删除时下架。

失败记成 showroom_status=failed，不挡住审核和发布。补推时机与门户申请摘要一样：
服务启动时扫一遍还没对齐的，以及下一次有作品同步成功时再带上前面失败的
（见 portal 的 PortalApplySync：失败启动时与下次推送时补推）。
门户按来源 aigc + 作品 ID 更新同一行，重复推送不会多出作品。
"""
import asyncio
import logging

from . import config, portal, presets, store

log = logging.getLogger("studio.showroom")

TARGETS = {"park": "园区作品展厅", "edu": "校园作品广场"}

_queue: asyncio.Queue | None = None
_worker: asyncio.Task | None = None


def action_for(job: dict) -> tuple:
    """按作品现在的状态决定展厅里该公开还是下架"""
    visible = (job.get("published") and job.get("review_status") == "approved" and not job.get("hidden")
               and job.get("status") == "succeeded")
    return ("publish", "") if visible else ("withdraw", "已在 AIGC 创作平台撤回或撤下")


def _payload(job: dict, user: dict, action: str, note: str, base: str) -> dict:
    return dict(
        store.author_ref(user),
        jobId=job["id"],
        action=action,
        note=(note or "")[:200],
        prompt=(job.get("prompt") or "")[:1500],
        modeLabel=presets.MODES.get(job.get("mode") or "t2v", ""),
        pageUrl="%s/work/%s" % (base, job["id"]),
        coverUrl=("%s/files/%s" % (base, job["poster_file"])) if job.get("poster_file") else "",
        mediaUrl=("%s/files/%s" % (base, job["video_file"])) if job.get("video_file") else "",
    )


async def sync_job(job: dict, action: str, note: str = "") -> str:
    """同步一件。返回 ok（已对齐）、retry（这个展厅暂时连不上，本轮先停）、skip（这件先跳过，不挡住别的）。"""
    target = job.get("publish_target") or ""
    name = TARGETS.get(target, target or "作品展厅")
    portal_cfg = config.PORTALS.get(target)
    if not portal_cfg:
        store.update_job(job["id"], showroom_status="failed", showroom_error="展厅未接通")
        return "skip"
    user = store.get_user(job.get("user_id")) or {}
    if not user:
        store.update_job(job["id"], showroom_status="failed", showroom_error="作者账号不存在")
        return "skip"
    base = portal_cfg.get("public_url") or config.PUBLIC_URL
    payload = _payload(job, user, action, note, base)
    try:
        data = await portal.sync_work(target, {k: str(v) for k, v in payload.items()})
    except portal.PortalError as e:
        store.update_job(job["id"], showroom_status="failed", showroom_error=str(e)[:300])
        log.warning("job %s 同步进%s失败：%s", job["id"], name, e)
        return "retry" if e.transient else "skip"
    work_id = ""
    if isinstance(data, dict) and data.get("workId"):
        work_id = str(data.get("workId"))
    store.update_job(
        job["id"],
        showroom_status="synced" if action == "publish" else "withdrawn",
        showroom_error="",
        showroom_work_id=work_id or (job.get("showroom_work_id") or ""),
    )
    log.info("job %s %s %s", job["id"], "同步进" if action == "publish" else "下架自", name)
    return "ok"


async def flush(limit: int = 20) -> int:
    """补推还没对齐的。某个展厅连不上就先停这个展厅，别的展厅继续；单件的业务错误不挡住后面的。"""
    down = set()
    done = 0
    for job in store.showroom_pending(limit):
        target = job.get("publish_target") or ""
        if target in down:
            continue
        fresh = store.get_job(job["id"]) or job
        result = await sync_job(fresh, *action_for(fresh))
        if result == "retry":
            down.add(target)
            continue
        if result == "ok":
            done += 1
    return done


def start() -> None:
    global _queue, _worker
    if _worker is not None and not _worker.done():
        return
    _queue = asyncio.Queue()
    _worker = asyncio.create_task(_loop())


def schedule(job_id: str, action: str = "", note: str = "") -> None:
    """后台同步一件。成功后再补推其他还没对齐的。"""
    start()
    _queue.put_nowait(("job", job_id, action, note))


def schedule_flush(limit: int = 200) -> None:
    start()
    _queue.put_nowait(("flush", limit, "", ""))


async def _loop() -> None:
    while True:
        kind, a, b, c = await _queue.get()
        try:
            if kind == "flush":
                n = await flush(int(a or 200))
                if n:
                    log.info("展厅补推完成 %d 件", n)
            else:
                job = store.get_job(a)
                if job:
                    action, note = (b, c) if b else action_for(job)
                    if await sync_job(job, action, note) == "ok":
                        await flush(20)
        except Exception:
            log.exception("展厅同步异常")
        finally:
            _queue.task_done()

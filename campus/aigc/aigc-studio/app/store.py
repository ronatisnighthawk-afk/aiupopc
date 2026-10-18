"""作品库：SQLite 存任务和成品，进程重启后历史还在。"""
import json
import sqlite3
import threading
import time
import uuid

from . import config

DB_PATH = config.DATA / "studio.db"
_lock = threading.Lock()

SCHEMA = """
CREATE TABLE IF NOT EXISTS jobs (
    id          TEXT PRIMARY KEY,
    task_id     TEXT,
    model       TEXT NOT NULL,
    vendor      TEXT,
    label       TEXT,
    mode        TEXT,
    prompt      TEXT,
    form        TEXT,
    payload     TEXT,
    status      TEXT NOT NULL,
    video_url   TEXT,
    local_file  TEXT,
    error       TEXT,
    meta        TEXT,
    created_at  REAL NOT NULL,
    updated_at  REAL NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_jobs_created ON jobs(created_at DESC);
"""

# 终态：轮询到这些就停
TERMINAL = {"succeeded", "success", "failed", "error", "cancelled", "canceled"}


def _conn() -> sqlite3.Connection:
    c = sqlite3.connect(DB_PATH, timeout=30)
    c.row_factory = sqlite3.Row
    return c


def init() -> None:
    with _lock, _conn() as c:
        c.executescript(SCHEMA)


def _row_to_dict(r: sqlite3.Row) -> dict:
    d = dict(r)
    for k in ("form", "payload", "meta"):
        if d.get(k):
            try:
                d[k] = json.loads(d[k])
            except Exception:
                d[k] = {}
        else:
            d[k] = {}
    return d


def create(model: str, vendor: str, label: str, mode: str, prompt: str,
           form: dict, payload: dict) -> str:
    job_id = uuid.uuid4().hex[:12]
    now = time.time()
    # payload 里的参考图可能是几 MB 的 base64，落库前换成占位，免得把 db 撑爆
    slim = dict(payload)
    if slim.get("images"):
        slim["images"] = ["<image %d>" % (i + 1) for i in range(len(slim["images"]))]
    with _lock, _conn() as c:
        c.execute(
            "INSERT INTO jobs (id, model, vendor, label, mode, prompt, form, payload,"
            " status, created_at, updated_at) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
            (job_id, model, vendor, label, mode, prompt,
             json.dumps(form, ensure_ascii=False),
             json.dumps(slim, ensure_ascii=False),
             "pending", now, now),
        )
    return job_id


def update(job_id: str, **fields) -> None:
    if not fields:
        return
    for k in ("meta",):
        if k in fields and not isinstance(fields[k], str):
            fields[k] = json.dumps(fields[k], ensure_ascii=False)
    fields["updated_at"] = time.time()
    cols = ", ".join("%s = ?" % k for k in fields)
    with _lock, _conn() as c:
        c.execute("UPDATE jobs SET %s WHERE id = ?" % cols, list(fields.values()) + [job_id])


def get(job_id: str):
    with _lock, _conn() as c:
        r = c.execute("SELECT * FROM jobs WHERE id = ?", (job_id,)).fetchone()
    return _row_to_dict(r) if r else None


def listing(limit: int = 200, status: str = "") -> list:
    sql = "SELECT * FROM jobs"
    args = []
    if status == "active":
        marks = ",".join("?" * len(TERMINAL))
        sql += " WHERE status NOT IN (%s)" % marks
        args += sorted(TERMINAL)
    elif status:
        sql += " WHERE status = ?"
        args.append(status)
    sql += " ORDER BY created_at DESC LIMIT ?"
    args.append(limit)
    with _lock, _conn() as c:
        rows = c.execute(sql, args).fetchall()
    return [_row_to_dict(r) for r in rows]


def unfinished() -> list:
    """进程重启后捡回还没跑完的任务，继续轮询。"""
    marks = ",".join("?" * len(TERMINAL))
    with _lock, _conn() as c:
        rows = c.execute(
            "SELECT * FROM jobs WHERE status NOT IN (%s) AND task_id IS NOT NULL" % marks,
            sorted(TERMINAL),
        ).fetchall()
    return [_row_to_dict(r) for r in rows]


def delete(job_id: str) -> bool:
    job = get(job_id)
    if not job:
        return False
    if job.get("local_file"):
        f = config.DATA / "videos" / job["local_file"]
        try:
            f.unlink(missing_ok=True)
        except Exception:
            pass
    with _lock, _conn() as c:
        c.execute("DELETE FROM jobs WHERE id = ?", (job_id,))
    return True


def stats() -> dict:
    with _lock, _conn() as c:
        rows = c.execute("SELECT status, COUNT(*) n FROM jobs GROUP BY status").fetchall()
    out = {r["status"]: r["n"] for r in rows}
    out["total"] = sum(out.values())
    return out

"""数据存储（SQLite）：用户、素材、生成任务、分镜项目。"""
import json
import sqlite3
import threading
import time
import uuid

from . import config

_lock = threading.RLock()

SCHEMA = """
CREATE TABLE IF NOT EXISTS users (
    id              TEXT PRIMARY KEY,          -- u:平台用户 ID（统一认证）；老账号是 版本:门户用户 ID（各版本的门户用户 ID 可能相同）
    edition         TEXT,                      -- park = 园区/政府版，edu = 校园版
    portal_user_id  TEXT,                      -- 门户里的用户 ID
    username        TEXT,
    nickname        TEXT,
    settled         INTEGER DEFAULT 0,         -- 是否已入驻 OPC
    is_admin        INTEGER DEFAULT 0,
    newapi_user_id  INTEGER,
    newapi_username TEXT,
    token_key       TEXT,                      -- 该用户在 Token 平台的令牌，生成时扣他自己的余额
    created_at      REAL NOT NULL,
    last_login_at   REAL
);

CREATE TABLE IF NOT EXISTS assets (
    id          TEXT PRIMARY KEY,
    user_id     TEXT NOT NULL,
    kind        TEXT NOT NULL,                 -- image / video / audio
    file        TEXT NOT NULL,
    poster      TEXT,                          -- 视频封面
    name        TEXT,
    mime        TEXT,
    size        INTEGER,
    width       INTEGER,
    height      INTEGER,
    duration    REAL,
    created_at  REAL NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_assets_user ON assets(user_id, created_at DESC);

CREATE TABLE IF NOT EXISTS jobs (
    id              TEXT PRIMARY KEY,
    user_id         TEXT,
    task_id         TEXT,
    model           TEXT NOT NULL,
    label           TEXT,
    mode            TEXT,                      -- t2v / i2v / flf / ref
    prompt          TEXT,
    params          TEXT,                      -- 比例、分辨率、时长、音效等
    inputs          TEXT,                      -- 用到的素材与角色
    status          TEXT NOT NULL,             -- pending / queued / running / succeeded / failed
    progress        TEXT,
    error           TEXT,
    video_url       TEXT,
    video_file      TEXT,
    poster_file     TEXT,
    last_frame_url  TEXT,
    last_frame_file TEXT,
    width           INTEGER,
    height          INTEGER,
    duration        REAL,
    parent_id       TEXT,                      -- 尾帧续写的上一段
    project_id      TEXT,
    shot_index      INTEGER,
    favorite        INTEGER DEFAULT 0,
    published       INTEGER DEFAULT 0,
    published_at    REAL,
    hidden          INTEGER DEFAULT 0,         -- 管理员从灵感广场撤下
    review_status   TEXT DEFAULT '',           -- 发布审核：pending 待审核 / approved 已通过 / rejected 未通过
    review_note     TEXT,                      -- 驳回原因
    reviewed_at     REAL,
    reviewed_by     TEXT,
    publish_target  TEXT DEFAULT '',           -- 发布到哪个门户的作品展厅：park 园区作品展厅 / edu 校园作品广场
    showroom_status TEXT DEFAULT '',           -- 同步进门户展厅：synced 已同步 / withdrawn 已下架 / failed 失败（启动时、下次同步成功时、管理员点「重新同步」时补推）
    showroom_error  TEXT,
    showroom_work_id TEXT,                     -- 门户 portal_work 的作品ID
    aigc_labeled    INTEGER DEFAULT 0,         -- 成片文件已写入隐式标识：1 已写 / 0 待补写 / -1 文件不在
    created_at      REAL NOT NULL,
    updated_at      REAL NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_jobs_user ON jobs(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_jobs_gallery ON jobs(published, hidden, published_at DESC);
CREATE INDEX IF NOT EXISTS idx_jobs_project ON jobs(project_id, shot_index);

CREATE TABLE IF NOT EXISTS projects (
    id          TEXT PRIMARY KEY,
    user_id     TEXT NOT NULL,
    title       TEXT,
    story       TEXT,
    style       TEXT,
    settings    TEXT,                          -- 模型、比例、分辨率、音效、是否尾帧衔接
    shots       TEXT,                          -- [{title, prompt, duration, job_id}]
    merged_file TEXT,
    merge_status TEXT,
    merge_error TEXT,
    created_at  REAL NOT NULL,
    updated_at  REAL NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_projects_user ON projects(user_id, updated_at DESC);
"""

JSON_FIELDS = {"params", "inputs", "settings", "shots"}
TERMINAL = {"succeeded", "failed"}


def _conn() -> sqlite3.Connection:
    c = sqlite3.connect(config.DB_PATH, timeout=30)
    c.row_factory = sqlite3.Row
    return c


def init() -> None:
    with _lock, _conn() as c:
        cols = [r["name"] for r in c.execute("PRAGMA table_info(jobs)").fetchall()]
        if cols and "user_id" not in cols:
            # 老版本（单人工作台）的作品表，留档不删
            c.execute("ALTER TABLE jobs RENAME TO jobs_v1")
        c.executescript(SCHEMA)
        # 单版本时代的用户表：补上版本列，用户编号加上版本前缀（作品、素材、分镜一起改）
        user_cols = [r["name"] for r in c.execute("PRAGMA table_info(users)").fetchall()]
        for col in ("edition", "portal_user_id"):
            if col not in user_cols:
                c.execute("ALTER TABLE users ADD COLUMN %s TEXT" % col)
        # 发布审核：老库补字段；审核功能上线前已发布的作品视为已通过
        job_cols = [r["name"] for r in c.execute("PRAGMA table_info(jobs)").fetchall()]
        for col, ddl in (("review_status", "TEXT DEFAULT ''"), ("review_note", "TEXT"),
                         ("reviewed_at", "REAL"), ("reviewed_by", "TEXT"), ("publish_target", "TEXT DEFAULT ''"),
                         ("showroom_status", "TEXT DEFAULT ''"), ("showroom_error", "TEXT"), ("showroom_work_id", "TEXT"),
                         ("aigc_labeled", "INTEGER DEFAULT 0")):
            if col not in job_cols:
                c.execute("ALTER TABLE jobs ADD COLUMN %s %s" % (col, ddl))
                if col == "review_status":
                    c.execute("UPDATE jobs SET review_status = 'approved' WHERE published = 1")
        for r in c.execute("SELECT id FROM users WHERE id NOT LIKE '%:%'").fetchall():
            old, new = r["id"], "%s:%s" % (config.DEFAULT_EDITION, r["id"])
            c.execute("UPDATE users SET id = ?, edition = ?, portal_user_id = ? WHERE id = ?",
                      (new, config.DEFAULT_EDITION, old, old))
            for table in ("jobs", "assets", "projects"):
                c.execute("UPDATE %s SET user_id = ? WHERE user_id = ?" % table, (new, old))


def _row(r):
    if r is None:
        return None
    d = dict(r)
    for k in JSON_FIELDS & d.keys():
        try:
            d[k] = json.loads(d[k]) if d[k] else ({} if k in ("params", "settings") else [])
        except ValueError:
            d[k] = {} if k in ("params", "settings") else []
    return d


def _dump(fields: dict) -> dict:
    out = {}
    for k, v in fields.items():
        out[k] = json.dumps(v, ensure_ascii=False) if k in JSON_FIELDS and not isinstance(v, str) and v is not None else v
    return out


def new_id(n: int = 12) -> str:
    return uuid.uuid4().hex[:n]


# ------------------------------------------------------------------ 用户

def is_unified(uid: str) -> bool:
    """统一认证的用户（编号 u:平台用户 ID）：三个入口是同一个人"""
    return str(uid or "").startswith("u:")


def author_ref(user: dict) -> dict:
    """门户里认作者用的身份：统一认证的用户给平台用户ID，老账号给门户用户ID"""
    if is_unified(user.get("id")):
        return {"platformUserId": str(user["id"]).split(":", 1)[1]}
    return {"userId": str(user.get("portal_user_id") or "")}


def upsert_user(info: dict, edition: str) -> dict:
    """门户换票得到的用户信息落库。
    统一认证下换票结果带 platformUserId（公共 AI 平台的用户）：用户编号 = u:平台用户 ID，三个入口看到同一批作品；
    没带的（没关联平台的老账号、没开统一认证的门户）用户编号 = 版本:门户用户 ID。
    edition、portal_user_id 记最近一次登录的入口，查余额和消耗走它（统一认证下各入口查到的是同一份余额）。"""
    now = time.time()
    portal_uid = str(info["userId"])
    legacy_uid = "%s:%s" % (edition, portal_uid)
    unified = str(info.get("platformUserId") or "").strip()
    uid = "u:%s" % unified if unified else legacy_uid
    with _lock, _conn() as c:
        exists = c.execute("SELECT id FROM users WHERE id = ?", (uid,)).fetchone()
        if unified and not exists and c.execute("SELECT id FROM users WHERE id = ?", (legacy_uid,)).fetchone():
            # 统一认证前在这个入口用过：老编号连同作品、素材、分镜一起迁到统一编号
            c.execute("UPDATE users SET id = ? WHERE id = ?", (uid, legacy_uid))
            for table in ("jobs", "assets", "projects"):
                c.execute("UPDATE %s SET user_id = ? WHERE user_id = ?" % table, (uid, legacy_uid))
            exists = True
        values = (
            info.get("userName"), info.get("nickName"), 1 if info.get("settled") else 0,
            1 if info.get("admin") else 0, info.get("newapiUserId"), info.get("newapiUsername"),
            info.get("tokenKey"), now, edition, portal_uid,
        )
        if exists:
            c.execute(
                "UPDATE users SET username=?, nickname=?, settled=?, is_admin=?, newapi_user_id=?, newapi_username=?,"
                " token_key=?, last_login_at=?, edition=?, portal_user_id=? WHERE id=?",
                values + (uid,),
            )
        else:
            c.execute(
                "INSERT INTO users (username, nickname, settled, is_admin, newapi_user_id, newapi_username, token_key,"
                " last_login_at, edition, portal_user_id, id, created_at) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                values + (uid, now),
            )
    return get_user(uid)


def get_user(uid: str):
    with _lock, _conn() as c:
        return _row(c.execute("SELECT * FROM users WHERE id = ?", (uid,)).fetchone())


def nicknames(ids) -> dict:
    ids = list({i for i in ids if i})
    if not ids:
        return {}
    marks = ",".join("?" * len(ids))
    with _lock, _conn() as c:
        rows = c.execute("SELECT id, nickname, username FROM users WHERE id IN (%s)" % marks, ids).fetchall()
    return {r["id"]: (r["nickname"] or r["username"] or "社区成员") for r in rows}


# ------------------------------------------------------------------ 素材

def create_asset(**fields) -> dict:
    fields.setdefault("id", new_id(16))
    fields.setdefault("created_at", time.time())
    cols = ", ".join(fields)
    with _lock, _conn() as c:
        c.execute("INSERT INTO assets (%s) VALUES (%s)" % (cols, ",".join("?" * len(fields))), list(fields.values()))
    return get_asset(fields["id"])


def get_asset(asset_id: str):
    with _lock, _conn() as c:
        return _row(c.execute("SELECT * FROM assets WHERE id = ?", (asset_id,)).fetchone())


def list_assets(user_id: str, kind: str = "", limit: int = 200) -> list:
    sql, args = "SELECT * FROM assets WHERE user_id = ?", [user_id]
    if kind:
        sql += " AND kind = ?"
        args.append(kind)
    sql += " ORDER BY created_at DESC LIMIT ?"
    args.append(limit)
    with _lock, _conn() as c:
        return [_row(r) for r in c.execute(sql, args).fetchall()]


def delete_asset(asset_id: str, user_id: str) -> bool:
    with _lock, _conn() as c:
        return c.execute("DELETE FROM assets WHERE id = ? AND user_id = ?", (asset_id, user_id)).rowcount > 0


# ------------------------------------------------------------------ 生成任务

def create_job(**fields) -> dict:
    now = time.time()
    fields.setdefault("id", new_id())
    fields.setdefault("status", "pending")
    fields["created_at"] = fields["updated_at"] = now
    fields = _dump(fields)
    cols = ", ".join(fields)
    with _lock, _conn() as c:
        c.execute("INSERT INTO jobs (%s) VALUES (%s)" % (cols, ",".join("?" * len(fields))), list(fields.values()))
    return get_job(fields["id"])


def update_job(job_id: str, **fields) -> None:
    if not fields:
        return
    fields = _dump(fields)
    fields["updated_at"] = time.time()
    sets = ", ".join("%s = ?" % k for k in fields)
    with _lock, _conn() as c:
        c.execute("UPDATE jobs SET %s WHERE id = ?" % sets, list(fields.values()) + [job_id])


def get_job(job_id: str):
    with _lock, _conn() as c:
        return _row(c.execute("SELECT * FROM jobs WHERE id = ?", (job_id,)).fetchone())


def list_jobs(user_id: str, *, status: str = "", favorite: bool = False, published: bool = False,
              project_id: str = "", keyword: str = "", limit: int = 60, offset: int = 0) -> list:
    sql, args = "SELECT * FROM jobs WHERE user_id = ?", [user_id]
    if status == "active":
        sql += " AND status NOT IN ('succeeded', 'failed')"
    elif status:
        sql += " AND status = ?"
        args.append(status)
    if favorite:
        sql += " AND favorite = 1"
    if published:
        sql += " AND published = 1"
    if project_id:
        sql += " AND project_id = ?"
        args.append(project_id)
    if keyword:
        sql += " AND prompt LIKE ?"
        args.append("%" + keyword + "%")
    sql += " ORDER BY created_at DESC LIMIT ? OFFSET ?"
    args += [limit, offset]
    with _lock, _conn() as c:
        return [_row(r) for r in c.execute(sql, args).fetchall()]


def count_jobs(user_id: str) -> dict:
    with _lock, _conn() as c:
        rows = c.execute("SELECT status, COUNT(*) n FROM jobs WHERE user_id = ? GROUP BY status", (user_id,)).fetchall()
    out = {r["status"]: r["n"] for r in rows}
    out["total"] = sum(out.values())
    return out


def unfinished_jobs() -> list:
    with _lock, _conn() as c:
        rows = c.execute(
            "SELECT * FROM jobs WHERE status NOT IN ('succeeded', 'failed') AND task_id IS NOT NULL"
        ).fetchall()
    return [_row(r) for r in rows]


def delete_job(job_id: str) -> None:
    with _lock, _conn() as c:
        c.execute("DELETE FROM jobs WHERE id = ?", (job_id,))


def gallery(limit: int = 40, offset: int = 0, mode: str = "") -> list:
    # 只展示审核通过的作品
    sql = "SELECT * FROM jobs WHERE published = 1 AND hidden = 0 AND status = 'succeeded' AND review_status = 'approved'"
    args = []
    if mode:
        sql += " AND mode = ?"
        args.append(mode)
    sql += " ORDER BY published_at DESC LIMIT ? OFFSET ?"
    args += [limit, offset]
    with _lock, _conn() as c:
        return [_row(r) for r in c.execute(sql, args).fetchall()]


def review_queue(status: str = "pending", limit: int = 100) -> list:
    """待审核（或已处理）的发布申请，按提交时间排序"""
    with _lock, _conn() as c:
        # 待审核按提交先后排队；已处理的按审核时间倒序
        order = "published_at ASC" if status == "pending" else "reviewed_at DESC"
        rows = c.execute(
            "SELECT * FROM jobs WHERE review_status = ? AND status = 'succeeded' ORDER BY %s LIMIT ?" % order,
            (status, limit),
        ).fetchall()
    return [_row(r) for r in rows]


def showroom_pending(limit: int = 200) -> list:
    """该进展厅还没对齐的作品，启动时和下一次同步成功时补推。

    该公开但还不是 synced（含没来得及写失败、进程中途停掉）；
    该下架但状态还是 synced / failed（撤回、驳回、撤下之后没推成功）。
    门户按 source=aigc 与作品 ID 更新同一行，重复推不会多出作品。
    """
    visible = "published = 1 AND COALESCE(hidden, 0) = 0 AND status = 'succeeded' AND review_status = 'approved'"
    sql = (
        "SELECT * FROM jobs WHERE COALESCE(publish_target, '') != '' AND ("
        "( " + visible + " ) AND COALESCE(showroom_status, '') != 'synced'"
        " OR COALESCE(showroom_status, '') IN ('synced', 'failed') AND NOT ( " + visible + " )"
        ") ORDER BY updated_at LIMIT ?"
    )
    with _lock, _conn() as c:
        rows = c.execute(sql, (limit,)).fetchall()
    return [_row(r) for r in rows]


def unlabeled_videos(limit: int = 50) -> list:
    """成片已落盘、隐式标识还没写上的作品（启动时补写）"""
    with _lock, _conn() as c:
        rows = c.execute(
            "SELECT * FROM jobs WHERE status = 'succeeded' AND COALESCE(video_file, '') != ''"
            " AND COALESCE(aigc_labeled, 0) = 0 ORDER BY updated_at LIMIT ?",
            (limit,),
        ).fetchall()
    return [_row(r) for r in rows]


def count_pending_reviews() -> int:
    with _lock, _conn() as c:
        return c.execute("SELECT COUNT(*) FROM jobs WHERE review_status = 'pending' AND status = 'succeeded'").fetchone()[0]


# ------------------------------------------------------------------ 分镜项目

def create_project(**fields) -> dict:
    now = time.time()
    fields.setdefault("id", new_id())
    fields["created_at"] = fields["updated_at"] = now
    fields = _dump(fields)
    cols = ", ".join(fields)
    with _lock, _conn() as c:
        c.execute("INSERT INTO projects (%s) VALUES (%s)" % (cols, ",".join("?" * len(fields))), list(fields.values()))
    return get_project(fields["id"])


def update_project(project_id: str, **fields) -> None:
    fields = _dump(fields)
    fields["updated_at"] = time.time()
    sets = ", ".join("%s = ?" % k for k in fields)
    with _lock, _conn() as c:
        c.execute("UPDATE projects SET %s WHERE id = ?" % sets, list(fields.values()) + [project_id])


def get_project(project_id: str):
    with _lock, _conn() as c:
        return _row(c.execute("SELECT * FROM projects WHERE id = ?", (project_id,)).fetchone())


def list_projects(user_id: str, limit: int = 100) -> list:
    with _lock, _conn() as c:
        rows = c.execute(
            "SELECT * FROM projects WHERE user_id = ? ORDER BY updated_at DESC LIMIT ?", (user_id, limit)
        ).fetchall()
    return [_row(r) for r in rows]


def delete_project(project_id: str, user_id: str) -> None:
    with _lock, _conn() as c:
        c.execute("DELETE FROM projects WHERE id = ? AND user_id = ?", (project_id, user_id))
        c.execute("UPDATE jobs SET project_id = NULL WHERE project_id = ?", (project_id,))

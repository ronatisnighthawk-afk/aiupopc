"""运行期配置：优先读 data/config.json（界面里改的），回落到 .env / 环境变量。"""
import json
import os
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "data"
UPLOADS = DATA / "uploads"
CONFIG_FILE = DATA / "config.json"

DATA.mkdir(exist_ok=True)
UPLOADS.mkdir(exist_ok=True)

DEFAULTS = {
    "base_url": "",
    "api_key": "",
    "poll_interval": 3.0,
    "task_timeout": 900,
}


def _read_dotenv() -> dict:
    f = ROOT / ".env"
    out = {}
    if not f.exists():
        return out
    for line in f.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        k, v = line.split("=", 1)
        out[k.strip()] = v.strip().strip('"').strip("'")
    return out


def load() -> dict:
    cfg = dict(DEFAULTS)
    if CONFIG_FILE.exists():
        try:
            cfg.update(json.loads(CONFIG_FILE.read_text(encoding="utf-8")))
        except Exception:
            pass
    env = _read_dotenv()
    if not cfg.get("base_url"):
        cfg["base_url"] = env.get("NEWAPI_BASE_URL") or os.getenv("NEWAPI_BASE_URL", "")
    if not cfg.get("api_key"):
        cfg["api_key"] = env.get("NEWAPI_KEY") or os.getenv("NEWAPI_KEY", "")
    cfg["base_url"] = (cfg.get("base_url") or "").rstrip("/")
    return cfg


def save(patch: dict) -> dict:
    cfg = load()
    for k, v in patch.items():
        if v is not None and k in DEFAULTS:
            cfg[k] = v
    cfg["base_url"] = (cfg.get("base_url") or "").rstrip("/")
    CONFIG_FILE.write_text(json.dumps(cfg, ensure_ascii=False, indent=2), encoding="utf-8")
    return cfg


def is_ready() -> bool:
    c = load()
    return bool(c["base_url"] and c["api_key"])

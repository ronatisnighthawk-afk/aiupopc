"""运行配置：全部来自环境变量（由部署脚本从服务器的 secrets.env 生成），不在界面里改。"""
import os
from pathlib import Path
from urllib.parse import urlparse

ROOT = Path(__file__).resolve().parent.parent
DATA = Path(os.getenv("STUDIO_DATA", str(ROOT / "data")))
FILES = DATA / "files"  # 上传的素材、生成的视频、封面、尾帧、成片，文件名随机，可公开访问
DB_PATH = DATA / "studio.db"

DATA.mkdir(parents=True, exist_ok=True)
FILES.mkdir(parents=True, exist_ok=True)


def _env(name: str, default: str = "") -> str:
    return (os.getenv(name) or default).strip()


# Token 平台（new-api），容器内直连
NEWAPI_BASE_URL = _env("NEWAPI_BASE_URL", "http://newapi:3000").rstrip("/")

# 门户（统一身份）。一个创作平台同时服务三个版本：park = 园区/政府版，edu = 校园版，ai = 公共 AI 平台。
# 每个版本有自己的访问地址（PUBLIC_URL），用户从哪个地址进来，就用哪个版本的账号单点登录、显示哪个版本的文案；
# 各版本的账号与余额互相独立。变量：PARK_PORTAL_URL / PARK_PORTAL_API / PARK_SSO_SECRET / PARK_PUBLIC_URL，
# EDU_、AI_ 开头的同理。只服务一个版本时，也可以继续用不带前缀的旧变量（PORTAL_URL 等）加 STUDIO_EDITION。
EDITION_NAMES = ("park", "edu", "ai")
_LEGACY_EDITION = _env("STUDIO_EDITION", "park")


def _portal(edition: str) -> dict:
    prefix = edition.upper() + "_"

    def pick(key: str) -> str:
        return _env(prefix + key) or (_env(key) if edition == _LEGACY_EDITION else "")

    return {
        "edition": edition,
        # 浏览器跳转用公网地址，服务端换票据用内网地址
        "portal_url": pick("PORTAL_URL").rstrip("/"),
        "portal_api": pick("PORTAL_API").rstrip("/"),
        "sso_secret": pick("SSO_SECRET"),
        "public_url": pick("PUBLIC_URL").rstrip("/"),
    }


PORTALS = {e: p for e in EDITION_NAMES for p in [_portal(e)] if p["portal_url"] and p["portal_api"] and p["sso_secret"]}
DEFAULT_EDITION = _LEGACY_EDITION if _LEGACY_EDITION in PORTALS else next(iter(PORTALS), "park")
HOST_EDITION = {urlparse(p["public_url"]).hostname: e for e, p in PORTALS.items() if p["public_url"]}

# 本站公网地址：上游（火山方舟）通过它拉取参考图、参考视频；各版本的地址都指向同一个服务，用默认版本的即可
PUBLIC_URL = (PORTALS.get(DEFAULT_EDITION) or {}).get("public_url") or _env("PUBLIC_URL", "https://park-studio.aiupopc.cn").rstrip("/")

# 会话签名密钥
SESSION_SECRET = _env("SESSION_SECRET")
SESSION_COOKIE = "aiup_studio"
SESSION_DAYS = int(_env("SESSION_DAYS", "7"))

# AI 生成内容隐式标识（GB 45438-2025）里的「生成合成服务提供者」
AIGC_PRODUCER = _env("AIGC_PRODUCER", "AIupOPC")

# AI 帮写、分镜拆解用的文本模型（按顺序尝试）
CHAT_MODELS = [m.strip() for m in _env("CHAT_MODELS", "qwen3.8-flash,deepseek-flash").split(",") if m.strip()]

POLL_INTERVAL = float(_env("POLL_INTERVAL", "4"))
TASK_TIMEOUT = int(_env("TASK_TIMEOUT", "1800"))

# 素材限制（与火山方舟 Seedance 2.0 的输入限制一致）
MAX_IMAGE_BYTES = 30 * 1024 * 1024
MAX_VIDEO_BYTES = 50 * 1024 * 1024
MAX_AUDIO_BYTES = 15 * 1024 * 1024

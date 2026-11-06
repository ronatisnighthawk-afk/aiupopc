#!/usr/bin/env python3
# 把中文店面挂到 api.aiupopc.cn 的网关：拷贝静态文件，给 Caddy 加上只读目录，
# 并在 api 站点块里插入 GET/HEAD 路由。不改 new-api，不写 HomePageContent。
# 由 deploy-token.sh brand 调用。单独跑：python3 install-storefront.py
# 成功时向标准输出打印 KEY=value，供外壳决定 reload 还是重建容器。
import argparse
import shutil
import sys
import time
from pathlib import Path

FILES = (
    "token-home.html",
    "quickstart.html",
    "terms.html",
    "privacy.html",
    "storefront.css",
)

MATCHERS = """    # BEGIN aiupopc-storefront-matchers
    # 中文店面（静态文件 /srv/storefront）。只接 GET/HEAD，不改 new-api 的 HomePageContent。
    # /pricing、/login、/keys、/wallet、/usage-logs、/v1 仍走后面的 new-api。deploy-token.sh brand 维护这段。
    @storefront_home {
        method GET HEAD
        path / /token-home.html
    }
    @storefront_quickstart {
        method GET HEAD
        path /quickstart /quickstart.html
    }
    @storefront_terms {
        method GET HEAD
        path /terms /terms.html
    }
    @storefront_privacy {
        method GET HEAD
        path /privacy /privacy.html
    }
    @storefront_asset {
        method GET HEAD
        path /storefront.css
    }
    # END aiupopc-storefront-matchers
"""

HANDLES = """        # BEGIN aiupopc-storefront-handles
        handle @storefront_home {
            root * /srv/storefront
            rewrite * /token-home.html
            header Cache-Control no-cache
            header X-Content-Type-Options nosniff
            file_server
        }
        handle @storefront_quickstart {
            root * /srv/storefront
            rewrite * /quickstart.html
            header Cache-Control no-cache
            header X-Content-Type-Options nosniff
            file_server
        }
        handle @storefront_terms {
            root * /srv/storefront
            rewrite * /terms.html
            header Cache-Control no-cache
            header X-Content-Type-Options nosniff
            file_server
        }
        handle @storefront_privacy {
            root * /srv/storefront
            rewrite * /privacy.html
            header Cache-Control no-cache
            header X-Content-Type-Options nosniff
            file_server
        }
        handle @storefront_asset {
            root * /srv/storefront
            header Cache-Control no-cache
            header X-Content-Type-Options nosniff
            file_server
        }
        # END aiupopc-storefront-handles
"""

VOLUME = "      - ./storefront:/srv/storefront:ro\n"
GUARDS = "      - ./guards:/etc/caddy/guards:ro\n"


def die(msg):
    print(msg, file=sys.stderr)
    raise SystemExit(1)


def backup(path: Path) -> Path:
    dest = path.with_name(path.name + time.strftime(".bak-%Y%m%d%H%M%S"))
    shutil.copy2(path, dest)
    return dest


def copy_files(src: Path, dest: Path) -> bool:
    missing = [name for name in FILES if not (src / name).is_file()]
    if missing:
        die("店面源文件缺失：" + "、".join(missing))
    dest.mkdir(parents=True, exist_ok=True)
    changed = False
    for name in FILES:
        target = dest / name
        data = (src / name).read_bytes()
        if not target.is_file() or target.read_bytes() != data:
            target.write_bytes(data)
            target.chmod(0o644)
            changed = True
    return changed


def upsert_block(block: str, begin: str, end: str, fresh: str, anchor: str) -> str:
    i = block.find(begin)
    j = block.find(end)
    if i != -1 or j != -1:
        if i == -1 or j == -1 or j < i:
            die("Caddyfile 里的店面标记不完整，请先人工看 api.aiupopc.cn 这一段")
        j2 = j + len(end)
        if block[j2:j2 + 1] == "\n":
            j2 += 1
        return block[:i] + fresh + block[j2:]
    if anchor not in block:
        die("api.aiupopc.cn 站点块里找不到插入位置：" + anchor.strip())
    if block.count(anchor) != 1:
        die("api.aiupopc.cn 站点块里的插入位置不唯一：" + anchor.strip())
    return block.replace(anchor, fresh + anchor, 1)


def patch_caddy(path: Path):
    text = path.read_text(encoding="utf-8")
    try:
        start = text.index("\napi.aiupopc.cn {\n")
        end = text.index("\n}\n", start)
    except ValueError:
        die("Caddyfile 里没有 api.aiupopc.cn 站点块")
    block = text[start:end]
    block = upsert_block(
        block,
        "    # BEGIN aiupopc-storefront-matchers",
        "    # END aiupopc-storefront-matchers",
        MATCHERS,
        "    route {\n",
    )
    block = upsert_block(
        block,
        "        # BEGIN aiupopc-storefront-handles",
        "        # END aiupopc-storefront-handles",
        HANDLES,
        "        import /etc/caddy/guards/ops-api.caddy\n",
    )
    if block.count("        handle {\n") != 1:
        die("插入店面路由后，api 站点块里的兜底 handle 不是唯一的，已停止")
    updated = text[:start] + block + text[end:]
    changed = updated != text
    bak = ""
    if changed:
        bak = str(backup(path))
        path.write_text(updated, encoding="utf-8")
    return changed, bak


def patch_compose(path: Path):
    text = path.read_text(encoding="utf-8")
    if "./storefront:/srv/storefront" in text:
        return False, ""
    if GUARDS not in text:
        die("compose.yaml 里没有 guards 挂载行，无法安全地加上店面目录")
    if text.count(GUARDS) != 1:
        die("compose.yaml 里的 guards 挂载行不唯一")
    updated = text.replace(GUARDS, GUARDS + VOLUME, 1)
    bak = str(backup(path))
    path.write_text(updated, encoding="utf-8")
    return True, bak


def main():
    here = Path(__file__).resolve().parent
    parser = argparse.ArgumentParser(description="安装 AIupOPC 中文店面到网关")
    parser.add_argument("--src", type=Path, default=here)
    parser.add_argument("--dest", type=Path, default=Path("/opt/edge/caddy/storefront"))
    parser.add_argument("--caddyfile", type=Path, default=Path("/opt/edge/caddy/Caddyfile"))
    parser.add_argument("--compose", type=Path, default=Path("/opt/edge/caddy/compose.yaml"))
    args = parser.parse_args()
    if not args.caddyfile.is_file():
        die("找不到 Caddyfile：" + str(args.caddyfile))
    if not args.compose.is_file():
        die("找不到 compose.yaml：" + str(args.compose))
    files_changed = copy_files(args.src, args.dest)
    caddy_changed, caddy_bak = patch_caddy(args.caddyfile)
    compose_changed, compose_bak = patch_compose(args.compose)
    print("FILES_CHANGED=" + ("yes" if files_changed else "no"))
    print("CADDY_CHANGED=" + ("yes" if caddy_changed else "no"))
    print("COMPOSE_CHANGED=" + ("yes" if compose_changed else "no"))
    print("CADDY_BACKUP=" + caddy_bak)
    print("COMPOSE_BACKUP=" + compose_bak)


if __name__ == "__main__":
    main()

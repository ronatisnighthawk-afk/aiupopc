#!/usr/bin/env bash
# 部署 AIGC 创作工作室（平台层，/opt/aiupopc-platform/aigc）：解包代码、写配置、构建、启动。可重复执行。
# 园区/政府版、校园版和公共 AI 平台共用这一个：park-studio 用园区版门户登录，edu-studio 用校园版门户登录，
# ai-studio 用 AI 平台账号登录；生成时用用户自己在 Token 超市的令牌。
# 本地打包（在仓库根目录）：tar -czf aiupopc-studio.tgz --exclude=node_modules --exclude=dist -C platform/aigc aigc-studio
# 传到服务器 /tmp/aiupopc-studio.tgz（编排文件改了再传 /tmp/aiupopc-aigc-compose.yaml），然后：
#   bash /opt/aiupopc-platform/aigc/deploy-aigc.sh
# 密钥：会话密钥 STUDIO_SESSION_SECRET 在平台层的 /opt/aiupopc-platform/secrets.env；
# 单点登录票据由各门户（含 AI 平台）签发，验证用的 SSO_SECRET 从各自的 secrets.env 读（门户地址、AIGC 地址取自各自的 config.env）。
# 三个入口的页面都由本容器直接提供（10-25 起不再经社区皮肤层的预构建副本），脚本最后会把 Caddy 的三个站点块写好。
set -euo pipefail
T=/opt/aiupopc-platform
A=$T/aigc
cd "$A"

log() { echo "$(date +%T) $*"; }

log "[0] 密钥（缺的才生成，只追加不覆盖）"
touch "$T/secrets.env"
chmod 600 "$T/secrets.env"
if ! grep -q "^STUDIO_SESSION_SECRET=" "$T/secrets.env"; then
  echo "STUDIO_SESSION_SECRET=$(openssl rand -hex 32)" >> "$T/secrets.env"
  log "  已生成 STUDIO_SESSION_SECRET"
fi
# 各处只取需要的几项，避免同名变量混在一起
portal_get() { grep "^$1=" "$2" | cut -d= -f2- || true; }
STUDIO_SESSION_SECRET=$(portal_get STUDIO_SESSION_SECRET "$T/secrets.env")
PORTAL_HOST=$(portal_get PORTAL_HOST /opt/aiupopc/config.env)
AIGC_HOST=$(portal_get AIGC_HOST /opt/aiupopc/config.env)
SSO_SECRET=$(portal_get SSO_SECRET /opt/aiupopc/secrets.env)
EDU_PORTAL_HOST=$(portal_get PORTAL_HOST /opt/aiupopc-campus/config.env)
EDU_AIGC_HOST=$(portal_get AIGC_HOST /opt/aiupopc-campus/config.env)
EDU_SSO_SECRET=$(portal_get SSO_SECRET /opt/aiupopc-campus/secrets.env)
AI_PORTAL_HOST=$(portal_get PORTAL_HOST "$T/config.env")
AI_AIGC_HOST=$(portal_get AIGC_HOST "$T/config.env")
AI_SSO_SECRET=$(portal_get SSO_SECRET "$T/secrets.env")
[ -n "$SSO_SECRET" ] || echo "  注意：没取到园区版的单点登录密钥，park-studio 暂时只能浏览、不能登录"
[ -n "$EDU_SSO_SECRET" ] || echo "  注意：没取到校园版的单点登录密钥，edu-studio 暂时只能浏览、不能登录"
[ -n "$AI_SSO_SECRET" ] && [ -n "$AI_AIGC_HOST" ] || echo "  注意：没取到 AI 平台的地址或单点登录密钥，ai-studio 暂时只能浏览、不能登录（先部署 AI 平台）"

log "[1] 代码与编排"
if [ -f /tmp/aiupopc-studio.tgz ]; then
  rm -rf aigc-studio
  tar -xzf /tmp/aiupopc-studio.tgz -C "$A"
  rm -f /tmp/aiupopc-studio.tgz
  log "  已解包新代码"
fi
if [ -f /tmp/aiupopc-aigc-compose.yaml ]; then
  mv /tmp/aiupopc-aigc-compose.yaml compose.yaml
  log "  compose.yaml 已更新"
fi
(
  umask 077
  cat > .env <<EOF
PORTAL_HOST=${PORTAL_HOST}
AIGC_HOST=${AIGC_HOST}
SSO_SECRET=${SSO_SECRET}
EDU_PORTAL_HOST=${EDU_PORTAL_HOST}
EDU_AIGC_HOST=${EDU_AIGC_HOST}
EDU_SSO_SECRET=${EDU_SSO_SECRET}
AI_PORTAL_HOST=${AI_PORTAL_HOST}
AI_AIGC_HOST=${AI_AIGC_HOST}
AI_SSO_SECRET=${AI_SSO_SECRET}
STUDIO_SESSION_SECRET=${STUDIO_SESSION_SECRET}
EOF
)

log "[2] 构建"
docker compose build
log "  构建完成"

log "[3] 启动"
docker compose up -d
ready=0
for _ in $(seq 1 30); do
  if docker compose exec -T studio python -c "import urllib.request as u; u.urlopen('http://127.0.0.1:8800/api/site', timeout=3)" >/dev/null 2>&1; then
    ready=1
    break
  fi
  sleep 2
done
[ "$ready" = 1 ] && log "  服务已就绪" || { echo "  服务没有起来，最近日志："; docker compose logs --tail 40 studio; exit 1; }

log "[4] 连通检查：Token 超市、各版本的单点登录接口"
docker compose exec -T studio python - <<'PY'
import asyncio
from app import config, portal

async def main():
    import httpx
    async with httpx.AsyncClient(timeout=10) as c:
        r = await c.get(config.NEWAPI_BASE_URL + "/api/status")
        print("  Token 超市：HTTP", r.status_code)
    for edition in config.PORTALS:
        try:
            await portal.exchange(edition, "0" * 48)
            print("  单点登录[%s]：意外成功（不应出现）" % edition)
        except portal.PortalError as e:
            # 期望「登录票据已过期」：说明网络通、共享密钥一致、接口已上线
            print("  单点登录[%s]：%s" % (edition, e))
    print("  访问地址与版本：", config.HOST_EDITION)

asyncio.run(main())
PY

log "[5] 网关：三个入口都直接由本容器提供（原地写回 Caddyfile，先备份）"
G=/opt/edge/caddy
changed=$(python3 - "$G/Caddyfile" "$AIGC_HOST" "$EDU_AIGC_HOST" "$AI_AIGC_HOST" <<'PY'
import re, shutil, sys, time
path, *hosts = sys.argv[1:]
hosts = [h for h in hosts if h]
block = lambda h: ["%s {" % h, "\tencode zstd gzip", "\treverse_proxy aigc-studio:8800", "}"]
lines = open(path, encoding="utf-8").read().split("\n")
out, i, done = [], 0, set()
while i < len(lines):
    m = re.match(r"^(\S+) \{$", lines[i])
    if m and m.group(1) in hosts:
        j = i
        while lines[j] != "}":
            j += 1
        out += block(m.group(1))
        done.add(m.group(1))
        i = j + 1
        continue
    out.append(lines[i])
    i += 1
for h in hosts:
    if h not in done:
        while out and out[-1] == "":
            out.pop()
        out += ["", "# AIGC 创作台（/opt/aiupopc-platform/aigc）"] + block(h) + [""]
new = "\n".join(out)
if new != open(path, encoding="utf-8").read():
    shutil.copy2(path, path + time.strftime(".bak-%Y%m%d%H%M%S"))
    with open(path, "r+", encoding="utf-8") as f:
        f.write(new)
        f.truncate()
    print("yes")
else:
    print("no")
PY
)
if ! docker exec caddy-caddy-1 caddy validate --config /etc/caddy/Caddyfile --adapter caddyfile > /dev/null 2>&1; then
  echo "  Caddyfile 校验失败，请用最新的 Caddyfile.bak-* 原地写回后排查" >&2
  exit 1
fi
if [ "$changed" = yes ]; then
  docker exec caddy-caddy-1 caddy reload --config /etc/caddy/Caddyfile --adapter caddyfile
  log "  网关已更新并重载"
else
  log "  网关无需改动"
fi

docker compose ps --format "table {{.Service}}\t{{.Status}}"
echo "AIGC-DONE $(date +%T)"

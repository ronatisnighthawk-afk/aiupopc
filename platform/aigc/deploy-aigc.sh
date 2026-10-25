#!/usr/bin/env bash
# 部署 AIGC 创作工作室（平台层，/opt/aiupopc-platform/aigc）：解包代码、写配置、构建、启动。可重复执行。
# 园区/政府版与校园版共用这一个：park-studio 用园区版门户登录，edu-studio 用校园版门户登录；生成时用用户自己在 Token 超市的令牌。
# 本地打包（在仓库根目录）：tar -czf aiupopc-studio.tgz --exclude=node_modules --exclude=dist -C platform/aigc aigc-studio
# 传到服务器 /tmp/aiupopc-studio.tgz（编排文件改了再传 /tmp/aiupopc-aigc-compose.yaml），然后：
#   bash /opt/aiupopc-platform/aigc/deploy-aigc.sh
# 密钥：会话密钥 STUDIO_SESSION_SECRET 在平台层的 /opt/aiupopc-platform/secrets.env；
# 单点登录票据由两个门户签发，验证用的 SSO_SECRET 从各门户的 secrets.env 读（门户地址、AIGC 地址取自各门户 config.env）。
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
set -a
. "$T/secrets.env"
set +a
# 两个门户：只取需要的几项，避免同名变量混在一起
portal_get() { grep "^$1=" "$2" | cut -d= -f2- || true; }
PORTAL_HOST=$(portal_get PORTAL_HOST /opt/aiupopc/config.env)
AIGC_HOST=$(portal_get AIGC_HOST /opt/aiupopc/config.env)
SSO_SECRET=$(portal_get SSO_SECRET /opt/aiupopc/secrets.env)
EDU_PORTAL_HOST=$(portal_get PORTAL_HOST /opt/aiupopc-campus/config.env)
EDU_AIGC_HOST=$(portal_get AIGC_HOST /opt/aiupopc-campus/config.env)
EDU_SSO_SECRET=$(portal_get SSO_SECRET /opt/aiupopc-campus/secrets.env)
[ -n "$SSO_SECRET" ] || echo "  注意：没取到园区版的单点登录密钥，park-studio 暂时只能浏览、不能登录"
[ -n "$EDU_SSO_SECRET" ] || echo "  注意：没取到校园版的单点登录密钥，edu-studio 暂时只能浏览、不能登录"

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

log "[4] 连通检查：Token 超市、两个门户的单点登录接口"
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

docker compose ps --format "table {{.Service}}\t{{.Status}}"
echo "AIGC-DONE $(date +%T)"

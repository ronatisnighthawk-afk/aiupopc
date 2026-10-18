#!/usr/bin/env bash
# 部署 AIupOPC AIGC 创作平台（/opt/aiupopc/aigc）：解包代码、写配置、构建、启动。可重复执行。
# 园区/政府版与校园版共用这一个：park-studio 用园区版门户登录，edu-studio 用校园版门户登录（校园版配置取自 /opt/aiupopc-campus）。
# 用法：bash /opt/aiupopc/aigc/deploy-aigc.sh
set -euo pipefail
B=/opt/aiupopc
A=$B/aigc
E=/opt/edge/caddy
cd "$A"

echo "[0] 随机密钥（缺的才生成，只追加不覆盖）"
for name in SSO_SECRET STUDIO_SESSION_SECRET; do
  if ! grep -q "^${name}=" "$B/secrets.env"; then
    echo "${name}=$(openssl rand -hex 32)" >> "$B/secrets.env"
    echo "  已生成 ${name}"
  fi
done
set -a
. "$B/config.env"
. "$B/secrets.env"
set +a

echo "[1] 代码与编排"
if [ -f /tmp/aiupopc-studio.tgz ]; then
  rm -rf aigc-studio
  tar -xzf /tmp/aiupopc-studio.tgz -C "$A"
  rm -f /tmp/aiupopc-studio.tgz
  echo "  已解包新代码"
fi
if [ -f /tmp/aiupopc-aigc-compose.yaml ]; then
  mv /tmp/aiupopc-aigc-compose.yaml compose.yaml
  echo "  compose.yaml 已更新"
fi
# 旧版把 Dockerfile 放在 aigc-studio 外面，新版在 aigc-studio/ 里
rm -f Dockerfile
# 校园版：门户地址、AIGC 地址和单点登录密钥（只取需要的三项，避免和园区版的同名变量混在一起）
C=/opt/aiupopc-campus
campus_get() { grep "^$1=" "$2" | cut -d= -f2- || true; }
EDU_PORTAL_HOST=$(campus_get PORTAL_HOST "$C/config.env")
EDU_AIGC_HOST=$(campus_get AIGC_HOST "$C/config.env")
EDU_SSO_SECRET=$(campus_get SSO_SECRET "$C/secrets.env")
[ -n "$EDU_SSO_SECRET" ] || echo "  注意：没取到校园版的单点登录密钥，edu-studio 暂时只能浏览、不能登录"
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

echo "[2] 构建 $(date +%T)"
docker compose build
echo "  构建完成 $(date +%T)"

echo "[3] 启动"
docker compose up -d
ready=0
for _ in $(seq 1 30); do
  if docker compose exec -T studio python -c "import urllib.request as u; u.urlopen('http://127.0.0.1:8800/api/site', timeout=3)" >/dev/null 2>&1; then
    ready=1
    break
  fi
  sleep 2
done
[ "$ready" = 1 ] && echo "  服务已就绪" || { echo "  服务没有起来，最近日志："; docker compose logs --tail 40 studio; exit 1; }

echo "[4] 连通检查：Token 平台模型、门户单点登录接口"
docker compose exec -T studio python - <<'PY'
import asyncio
from app import config, portal

async def main():
    import httpx
    async with httpx.AsyncClient(timeout=10) as c:
        r = await c.get(config.NEWAPI_BASE_URL + "/api/status")
        print("  Token 平台：HTTP", r.status_code)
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

echo "[5] 入口：改用门户统一登录，去掉 Basic Auth"
if grep -q "import /etc/caddy/guards/aigc.caddy" "$E/Caddyfile"; then
  backup="$E/Caddyfile.bak-$(date +%Y%m%d%H%M%S)"
  cp -p "$E/Caddyfile" "$backup"
  grep -v -e "^[[:space:]]*import /etc/caddy/guards/aigc.caddy" -e "账号口令见 /opt/aiupopc/ACCESS.txt" "$backup" > /tmp/Caddyfile.new
  # Caddyfile 是单文件挂载：原地覆盖写入，保持 inode 不变，容器里才能看到新内容
  cat /tmp/Caddyfile.new > "$E/Caddyfile"
  rm -f /tmp/Caddyfile.new
  if ! docker exec caddy-caddy-1 caddy validate --config /etc/caddy/Caddyfile --adapter caddyfile >/dev/null 2>&1; then
    cat "$backup" > "$E/Caddyfile"
    echo "  新配置校验失败，已还原" >&2
    exit 1
  fi
  docker exec caddy-caddy-1 caddy reload --config /etc/caddy/Caddyfile --adapter caddyfile
  echo "  Caddy 已重载"
else
  echo "  已经是统一登录，无需修改"
fi

echo "[6] ACCESS.txt"
(
  umask 077
  cat > "$B/ACCESS.txt" <<EOF
AIupOPC 社区（服务器 123.57.78.74，/opt/aiupopc）  更新于 $(date +%F)

门户：        https://${PORTAL_HOST}
运营后台：    https://${ADMIN_HOST}      admin / ${ADMIN_PASSWORD}
Token 平台：  https://${API_HOST}        沿用你 9 月 30 日设的 new-api 管理员账号
AIGC 创作：   https://${AIGC_HOST}（校园版：https://${EDU_AIGC_HOST}）  两个版本共用，各用自己门户的账号单点登录

重新部署：bash /opt/aiupopc/ruoyi/deploy-ruoyi.sh [server portal web]
          bash /opt/aiupopc/aigc/deploy-aigc.sh
所有随机密码见 secrets.env。本文件不要外发。
EOF
)
docker compose ps --format "table {{.Service}}\t{{.Status}}"
echo "AIGC-DONE $(date +%T)"

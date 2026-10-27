#!/usr/bin/env bash
# 部署 AIupOPC 校园版（edu.aiupopc.cn）：数据从 2026-10-07 的校园版备份恢复，代码已换成 AIupOPC 品牌。
# 用法：bash /opt/aiupopc-campus/deploy-campus.sh [要构建的服务...]
#   不带参数构建全部（campus-server campus-admin campus-portal）；例如只改了门户：deploy-campus.sh campus-portal
# 可重复执行：数据库只在第一次导入；品牌与结构补丁 SQL 每次都会执行（幂等）。
# 门户层只管门户：平台层（/opt/aiupopc-platform：公共 AI 平台、Token 超市、AIGC 的 edu-studio）两版共用、各自部署，
# 这里只读平台层给门户的调用密钥（要先部署平台层）。
set -euo pipefail
C=/opt/aiupopc-campus
B=/opt/backups/xiongan-campus-20261007
G=/opt/edge/caddy
cd "$C"

log() { echo "$(date +%T) $*"; }

log "[0] 随机密钥（缺的才生成，只追加不覆盖）"
# 只管门户自己的密钥：SSO_SECRET 签发 AIGC 单点登录票据；NEWAPI_ACCOUNT_SECRET 加密本门户开通的 Token 账号，
# 生成后不要再改，否则已开通的账号要全部重开
for name in SSO_SECRET NEWAPI_ACCOUNT_SECRET; do
  if ! grep -q "^${name}=" secrets.env; then
    echo "${name}=$(openssl rand -hex 32)" >> secrets.env
    log "  已生成 ${name}"
  fi
done
set -a
. ./config.env
. ./secrets.env
# 平台层给门户的调用密钥：Token 超市管理令牌（开户、充值，用户名前缀 edu）、公共 AI 平台内部接口密钥
# （AI 办公咨询与兑换码），以及三个站点共用的阿里云短信（没填时门户走测试模式）
platform_get() { grep "^$1=" /opt/aiupopc-platform/secrets.env 2>/dev/null | cut -d= -f2- || true; }
NEWAPI_ADMIN_TOKEN=$(platform_get NEWAPI_ADMIN_TOKEN)
PLATFORM_CLIENT_SECRET=$(platform_get PLATFORM_EDU_SECRET)
SMS_ACCESS_KEY_ID=$(platform_get SMS_ACCESS_KEY_ID)
SMS_ACCESS_KEY_SECRET=$(platform_get SMS_ACCESS_KEY_SECRET)
SMS_SIGNATURE=$(platform_get SMS_SIGNATURE)
SMS_TEMPLATE_ID=$(platform_get SMS_TEMPLATE_ID)
PORTAL_SMS_MOCK=true
[ -n "$SMS_ACCESS_KEY_ID" ] && PORTAL_SMS_MOCK=false
# 统一认证：账号中心是公共 AI 平台（登录、注册、找回密码都跳到平台）；config.env 里写 AUTH_MODE=local 可关掉，
# 改用本门户自己的账号（私有化部署时用）
if [ "${AUTH_MODE:-central}" = local ]; then
  PORTAL_AUTH_CENTRAL_URL=
else
  PORTAL_AUTH_CENTRAL_URL="https://$(grep '^PORTAL_HOST=' /opt/aiupopc-platform/config.env | cut -d= -f2-)"
fi
set +a
log "  统一认证：${PORTAL_AUTH_CENTRAL_URL:-关闭（本门户账号）}"
[ -n "$NEWAPI_ADMIN_TOKEN" ] || { echo "  /opt/aiupopc-platform/secrets.env 里没有 NEWAPI_ADMIN_TOKEN，先部署 Token 超市" >&2; exit 1; }
[ -n "$PLATFORM_CLIENT_SECRET" ] || { echo "  /opt/aiupopc-platform/secrets.env 里没有 PLATFORM_EDU_SECRET，先部署公共 AI 平台（deploy-platform.sh）" >&2; exit 1; }

wait_healthy() { # 项目目录 服务名
  local cid
  cid=$(cd "$1" && docker compose ps -q "$2")
  for _ in $(seq 1 90); do
    [ "$(docker inspect -f '{{.State.Health.Status}}' "$cid" 2>/dev/null)" = healthy ] && return 0
    sleep 2
  done
  echo "  $2 没有变成 healthy" >&2
  return 1
}

log "[1] 代码与编排文件"
if [ -f /tmp/campus-src.tgz ]; then
  rm -rf ruoyi/RuoYi-Vue-Plus ruoyi/plus-ui ruoyi/portal-web
  tar -xzf /tmp/campus-src.tgz -C "$C"
  rm -f /tmp/campus-src.tgz
  log "  已解包新代码"
fi
if [ -d /tmp/campus-deploy ]; then
  cp /tmp/campus-deploy/ruoyi-compose.yaml ruoyi/compose.yaml
  cp /tmp/campus-deploy/campus-rebrand.sql "$C/"
  rm -rf /tmp/campus-deploy
  log "  编排文件已更新"
fi
# 旧的北京服务器专用配置（端口映射、内存上限），这里不用
rm -f ruoyi/compose.override.yaml

log "[2] 编排变量与前端构建参数（密钥只写在服务器上）"
(
  umask 077
  cat > ruoyi/.env <<EOF
MYSQL_ROOT_PASSWORD=${MYSQL_ROOT_PASSWORD}
REDIS_PASSWORD=${RUOYI_REDIS_PASSWORD}
JWT_SECRET=${JWT_SECRET}
API_REQUEST_PRIVATE_KEY=${API_REQUEST_PRIVATE_KEY}
API_RESPONSE_PUBLIC_KEY=${API_RESPONSE_PUBLIC_KEY}
NEWAPI_ADMIN_TOKEN=${NEWAPI_ADMIN_TOKEN}
NEWAPI_ACCOUNT_SECRET=${NEWAPI_ACCOUNT_SECRET}
SSO_SECRET=${SSO_SECRET}
PLATFORM_CLIENT_SECRET=${PLATFORM_CLIENT_SECRET}
PORTAL_AUTH_CENTRAL_URL=${PORTAL_AUTH_CENTRAL_URL}
SMS_ACCESS_KEY_ID=${SMS_ACCESS_KEY_ID:-}
SMS_ACCESS_KEY_SECRET=${SMS_ACCESS_KEY_SECRET:-}
SMS_SIGNATURE=${SMS_SIGNATURE:-}
SMS_TEMPLATE_ID=${SMS_TEMPLATE_ID:-}
PORTAL_SMS_MOCK=${PORTAL_SMS_MOCK}
EOF
  cat > ruoyi/plus-ui/.env.production.local <<EOF
VITE_APP_RSA_PUBLIC_KEY = '${API_REQUEST_PUBLIC_KEY}'
VITE_APP_RSA_PRIVATE_KEY = '${API_RESPONSE_PRIVATE_KEY}'
EOF
  cat > ruoyi/portal-web/.env.production.local <<EOF
VITE_APP_RSA_PUBLIC_KEY = '${API_REQUEST_PUBLIC_KEY}'
VITE_APP_API_BASE_URL = 'https://${API_HOST}/v1'
VITE_APP_STUDIO_URL = 'https://${AIGC_HOST}'
VITE_APP_AUTH_CENTRAL_URL = '${PORTAL_AUTH_CENTRAL_URL}'
VITE_APP_AUTH_CLIENT = 'edu'
VITE_APP_ICP = '${ICP:-}'
EOF
)

log "[3] 构建镜像（逐个构建，避免同时占用太多内存）"
targets=("$@")
[ ${#targets[@]} -eq 0 ] && targets=(campus-server campus-admin campus-portal)
for t in "${targets[@]}"; do
  if [ "$t" = aigc ]; then
    log "  AIGC 属于平台层，用 /opt/aiupopc-platform/aigc/deploy-aigc.sh 部署，这里不构建"
    continue
  fi
  log "  构建 $t"
  (cd ruoyi && docker compose build "$t")
done

log "[4] 门户数据库"
(cd ruoyi && docker compose up -d campus-mysql campus-redis)
wait_healthy "$C/ruoyi" campus-mysql
if [ ! -f "$C/.ruoyi-restored" ]; then
  gunzip -c "$B/db/ry-vue.sql.gz" | (cd ruoyi && docker compose exec -T campus-mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot')
  touch "$C/.ruoyi-restored"
  log "  已从备份导入"
fi
(cd ruoyi && docker compose exec -T campus-mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot --default-character-set=utf8mb4 ry-vue') < "$C/campus-rebrand.sql"
# 与园区版共用的功能补丁（AI 办公等），可重复执行；本版后台的 AI 办公菜单隐藏（统一在公共 AI 平台管理）
for patch in portal-office.sql portal-office-remote.sql portal-capabilities.sql portal-capabilities-remote.sql portal-auth.sql portal-wallet.sql portal-notify.sql; do
  (cd ruoyi && docker compose exec -T campus-mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot --default-character-set=utf8mb4 ry-vue') < "$C/ruoyi/RuoYi-Vue-Plus/script/sql/$patch"
done
log "  品牌与结构补丁已执行"

log "[5] 启动"
(cd ruoyi && docker compose up -d)
for _ in $(seq 1 60); do
  # 不用 grep -q：日志很大时 grep 提前退出会让 docker compose logs 收到 SIGPIPE，在 pipefail 下被判为失败
  if (cd ruoyi && docker compose logs campus-server 2>/dev/null | grep "Started DromaraApplication" > /dev/null); then
    log "  后端已启动"
    break
  fi
  sleep 5
done

log "[6] 网关"
if ! grep -q "^${PORTAL_HOST} {" "$G/Caddyfile"; then
  cp "$G/Caddyfile" "$G/Caddyfile.bak-$(date +%Y%m%d%H%M%S)"
  cat >> "$G/Caddyfile" <<EOF

# AIupOPC 校园版（/opt/aiupopc-campus）；Token 超市与园区/政府版共用，见 ${API_HOST}
${PORTAL_HOST} {
	encode zstd gzip
	reverse_proxy campus-portal:80
}

${ADMIN_HOST} {
	encode zstd gzip
	reverse_proxy campus-admin:80
}

${AIGC_HOST} {
	encode zstd gzip
	reverse_proxy aigc-studio:8800
}
EOF
fi
docker exec caddy-caddy-1 caddy validate --config /etc/caddy/Caddyfile --adapter caddyfile >/dev/null
docker exec caddy-caddy-1 caddy reload --config /etc/caddy/Caddyfile --adapter caddyfile
log "  网关已重载"

(cd ruoyi && docker compose ps --format "table {{.Service}}\t{{.Status}}")
echo "CAMPUS-DONE $(date +%T)"

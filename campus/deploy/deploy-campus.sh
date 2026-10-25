#!/usr/bin/env bash
# 部署 AIupOPC 校园版（edu.aiupopc.cn）：数据从 2026-10-07 的校园版备份恢复，代码已换成 AIupOPC 品牌。
# 用法：bash /opt/aiupopc-campus/deploy-campus.sh [要构建的服务...]
#   不带参数构建全部（campus-server campus-admin campus-portal）；例如只改了门户：deploy-campus.sh campus-portal
# 可重复执行：数据库只在第一次导入；品牌与结构补丁 SQL 每次都会执行（幂等）。
# Token 超市与 AIGC 创作平台都和园区/政府版共用（/opt/aiupopc）：edu-studio 由 /opt/aiupopc/aigc 的同一个服务提供。
set -euo pipefail
C=/opt/aiupopc-campus
B=/opt/backups/xiongan-campus-20261007
G=/opt/edge/caddy
cd "$C"

log() { echo "$(date +%T) $*"; }

log "[0] 随机密钥（缺的才生成，只追加不覆盖）"
# NEWAPI_ACCOUNT_SECRET 用来加密已开通的 Token 平台账号，生成后不要再改，否则已开通的账号要全部重开
for name in SSO_SECRET NEWAPI_ACCOUNT_SECRET STUDIO_SESSION_SECRET; do
  if ! grep -q "^${name}=" secrets.env; then
    echo "${name}=$(openssl rand -hex 32)" >> secrets.env
    log "  已生成 ${name}"
  fi
done
set -a
. ./config.env
. ./secrets.env
# Token 平台两个版本共用：用园区版那套 new-api 的管理员系统令牌开通校园账号（用户名前缀 edu，与园区版区分）
NEWAPI_ADMIN_TOKEN=$(grep '^NEWAPI_ADMIN_TOKEN=' /opt/aiupopc/secrets.env | cut -d= -f2- || true)
# 短信服务（阿里云）两个版本共用，同样从园区版的 secrets.env 读取；没填时门户走测试模式
SMS_ACCESS_KEY_ID=$(grep '^SMS_ACCESS_KEY_ID=' /opt/aiupopc/secrets.env | cut -d= -f2- || true)
SMS_ACCESS_KEY_SECRET=$(grep '^SMS_ACCESS_KEY_SECRET=' /opt/aiupopc/secrets.env | cut -d= -f2- || true)
SMS_SIGNATURE=$(grep '^SMS_SIGNATURE=' /opt/aiupopc/secrets.env | cut -d= -f2- || true)
SMS_TEMPLATE_ID=$(grep '^SMS_TEMPLATE_ID=' /opt/aiupopc/secrets.env | cut -d= -f2- || true)
PORTAL_SMS_MOCK=true
[ -n "$SMS_ACCESS_KEY_ID" ] && PORTAL_SMS_MOCK=false
set +a
[ -n "$NEWAPI_ADMIN_TOKEN" ] || { echo "  /opt/aiupopc/secrets.env 里没有 NEWAPI_ADMIN_TOKEN，先部署园区版" >&2; exit 1; }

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
  rm -rf ruoyi/RuoYi-Vue-Plus ruoyi/plus-ui ruoyi/portal-web aigc/aigc-studio
  tar -xzf /tmp/campus-src.tgz -C "$C"
  rm -f /tmp/campus-src.tgz
  log "  已解包新代码"
fi
if [ -d /tmp/campus-deploy ]; then
  cp /tmp/campus-deploy/ruoyi-compose.yaml ruoyi/compose.yaml
  cp /tmp/campus-deploy/newapi-compose.yaml newapi/compose.yaml
  cp /tmp/campus-deploy/aigc-compose.yaml aigc/compose.yaml
  cp /tmp/campus-deploy/campus-rebrand.sql /tmp/campus-deploy/newapi-brand.sql "$C/"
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
VITE_APP_API_CONSOLE_URL = 'https://${API_HOST}'
VITE_APP_API_BASE_URL = 'https://${API_HOST}/v1'
VITE_APP_STUDIO_URL = 'https://${AIGC_HOST}'
VITE_APP_ICP = '${ICP:-}'
EOF
)

log "[3] 构建镜像（逐个构建，避免同时占用太多内存）"
targets=("$@")
[ ${#targets[@]} -eq 0 ] && targets=(campus-server campus-admin campus-portal)
for t in "${targets[@]}"; do
  if [ "$t" = aigc ]; then
    log "  AIGC 创作平台与园区版共用（/opt/aiupopc/aigc/deploy-aigc.sh），这里不构建"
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
# 与园区版共用的功能补丁（AI 办公等），可重复执行
(cd ruoyi && docker compose exec -T campus-mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot --default-character-set=utf8mb4 ry-vue') < "$C/ruoyi/RuoYi-Vue-Plus/script/sql/portal-office.sql"
log "  品牌与结构补丁已执行"

log "[5] Token 平台：与园区/政府版共用 /opt/aiupopc/newapi（${API_HOST}），这里不再单独部署"
# 校园版原来那套 new-api 是空的（没有渠道、令牌和调用记录），停掉；数据卷保留，需要时在 newapi/ 下 docker compose start 即可恢复
if [ -f newapi/compose.yaml ]; then
  (cd newapi && docker compose stop > /dev/null 2>&1) || true
fi

log "[6] 启动"
(cd ruoyi && docker compose up -d)
# AIGC 创作平台已与园区版共用：校园版原来的 AIGC 容器停掉（数据卷保留）
if [ -f aigc/compose.yaml ] && [ -n "$(cd aigc && docker compose ps -q 2>/dev/null)" ]; then
  (cd aigc && docker compose down > /dev/null 2>&1) || true
  log "  已停用校园版原来的 AIGC 容器（数据卷保留）"
fi
for _ in $(seq 1 60); do
  # 不用 grep -q：日志很大时 grep 提前退出会让 docker compose logs 收到 SIGPIPE，在 pipefail 下被判为失败
  if (cd ruoyi && docker compose logs campus-server 2>/dev/null | grep "Started DromaraApplication" > /dev/null); then
    log "  后端已启动"
    break
  fi
  sleep 5
done

log "[7] 网关"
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

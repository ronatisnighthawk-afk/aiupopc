#!/usr/bin/env bash
# 部署 Token 超市（new-api，api.aiupopc.cn）：公共平台层，园区版、校园版门户和公共 AI 平台都调用它。
# 服务器目录 /opt/aiupopc-platform/newapi（compose 项目名 newapi，容器与数据卷名称不变）；密钥在 /opt/aiupopc-platform/secrets.env。
# 用法：bash /opt/aiupopc-platform/newapi/deploy-token.sh [brand]
#   brand：再写一遍 newapi-brand.sql 里的站点名称、页脚、关于页（会覆盖在 Token 超市后台改过的这几项）
# 自动定价（/opt/aiupopc-platform/pricing，每天 04:00）用同一个管理令牌，见 pricing/aiupopc-pricing.cron。
set -euo pipefail
P=/opt/aiupopc-platform
N=$P/newapi
cd "$N"

log() { echo "$(date +%T) $*"; }

log "[0] 密钥（缺的才生成，只追加不覆盖）"
touch "$P/secrets.env"
chmod 600 "$P/secrets.env"
add_secret() { # 名称 值
  if ! grep -q "^$1=" "$P/secrets.env"; then
    echo "$1=$2" >> "$P/secrets.env"
    log "  已生成 $1"
  fi
}
add_secret NEWAPI_POSTGRES_PASSWORD "$(openssl rand -hex 16)"
add_secret NEWAPI_REDIS_PASSWORD "$(openssl rand -hex 16)"
add_secret NEWAPI_SESSION_SECRET "$(openssl rand -hex 32)"
add_secret NEWAPI_CRYPTO_SECRET "$(openssl rand -hex 32)"
# 管理员（用户 1）的系统访问令牌：门户开户、充值和自动定价都用它；new-api 的这个字段是 char(32)
add_secret NEWAPI_ADMIN_TOKEN "$(openssl rand -hex 16)"
set -a
. "$P/secrets.env"
set +a

log "[1] 编排变量"
(
  umask 077
  cat > .env.new <<EOF
NEW_API_VERSION=${NEW_API_VERSION:-v1.0.0-rc.37}
POSTGRES_PASSWORD=${NEWAPI_POSTGRES_PASSWORD}
REDIS_PASSWORD=${NEWAPI_REDIS_PASSWORD}
SESSION_SECRET=${NEWAPI_SESSION_SECRET}
CRYPTO_SECRET=${NEWAPI_CRYPTO_SECRET}
EOF
)
if [ -f .env ] && ! cmp -s .env .env.new; then
  # 数据库已经用旧密码初始化过：密码对不上就停下，免得 new-api 连不上自己的库
  for key in POSTGRES_PASSWORD REDIS_PASSWORD SESSION_SECRET CRYPTO_SECRET; do
    if [ "$(grep "^$key=" .env | cut -d= -f2-)" != "$(grep "^$key=" .env.new | cut -d= -f2-)" ]; then
      rm -f .env.new
      echo "  .env 里的 $key 和 secrets.env 不一致，先核对再部署" >&2
      exit 1
    fi
  done
fi
mv -f .env.new .env

log "[2] 启动"
docker compose up -d --pull never --wait --wait-timeout 180 > /dev/null
log "  状态：$(docker compose exec -T new-api wget -qO- http://localhost:3000/api/status | grep -o '"success":[a-z]*' | head -1)"

log "[3] 管理员系统令牌"
docker compose exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -q' <<EOF
update users set access_token = '${NEWAPI_ADMIN_TOKEN}', access_token_created_at = extract(epoch from now())::bigint
 where id = 1 and access_token is distinct from '${NEWAPI_ADMIN_TOKEN}';
EOF
log "  已就绪"

if [ "${1:-}" = brand ]; then
  log "[4] 站点品牌"
  docker compose exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -q' < newapi-brand.sql
  log "  已写入 newapi-brand.sql"
fi

docker compose ps --format "table {{.Service}}\t{{.Status}}"
echo "TOKEN-DONE $(date +%T)"

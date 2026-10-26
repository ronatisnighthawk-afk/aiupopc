#!/usr/bin/env bash
# 部署 Token 超市（new-api，api.aiupopc.cn）：公共平台层，园区版、校园版门户和公共 AI 平台都调用它。
# 服务器目录 /opt/aiupopc-platform/newapi（compose 项目名 newapi，容器与数据卷名称不变）；密钥在 /opt/aiupopc-platform/secrets.env。
# 用法：bash /opt/aiupopc-platform/newapi/deploy-token.sh [brand]
#   brand：再写一遍 newapi-brand.sql 里的站点名称、页脚、关于页、充值链接（会覆盖在后台改过的这几项），并部署首页 token-home.html
# 对外名称「AIupOPC 模型聚合平台」（2026-10-26 起对用户开放）；一键登录（OIDC）的配置由公共 AI 平台的 deploy-platform.sh 写入。
# 自动定价（/opt/aiupopc-platform/pricing，每天 04:00）用同一个管理令牌，见 pricing/aiupopc-pricing.cron。
# 管理令牌：new-api rc.41 起是具名访问令牌（nap_ 开头，库里只存 SHA-256 指纹，表 user_access_tokens）。网页上建要登录再做二次验证，
#   这里直接写库（和以前写 users.access_token 一样）；旧的系统令牌升级后还能用 30 天，旧值另存为 NEWAPI_ADMIN_TOKEN_LEGACY 备查。
#   换令牌：删掉 secrets.env 里的 NEWAPI_ADMIN_TOKEN 再跑本脚本，然后重新部署平台、园区、校园后端，最后在库里删掉旧的那条具名令牌。
# 升级前先用 upgrade-rehearsal.sh 在临时容器里演练，正式升级用 upgrade-prod.sh（备份、升级、检查）。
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
# 管理员（用户 1）的具名访问令牌：门户开户、充值、发券和自动定价都用它
gen_nap() { echo "nap_$(openssl rand -base64 96 | tr -dc 'A-Za-z0-9' | head -c 43)"; }
cur=$(grep -m1 '^NEWAPI_ADMIN_TOKEN=' "$P/secrets.env" | cut -d= -f2- || true)
if [ -z "$cur" ]; then
  echo "NEWAPI_ADMIN_TOKEN=$(gen_nap)" >> "$P/secrets.env"
  log "  已生成 NEWAPI_ADMIN_TOKEN（具名令牌）"
elif [[ "$cur" != nap_* ]]; then
  grep -q '^NEWAPI_ADMIN_TOKEN_LEGACY=' "$P/secrets.env" || echo "NEWAPI_ADMIN_TOKEN_LEGACY=$cur" >> "$P/secrets.env"
  tmp=$(mktemp "$P/.secrets.XXXXXX")
  grep -v '^NEWAPI_ADMIN_TOKEN=' "$P/secrets.env" > "$tmp"
  echo "NEWAPI_ADMIN_TOKEN=$(gen_nap)" >> "$tmp"
  chmod 600 "$tmp"
  mv -f "$tmp" "$P/secrets.env"
  log "  管理令牌换成具名令牌（旧的系统令牌另存为 NEWAPI_ADMIN_TOKEN_LEGACY，30 天内还能用）"
fi
set -a
. "$P/secrets.env"
set +a

log "[1] 编排变量"
(
  umask 077
  cat > .env.new <<EOF
NEW_API_VERSION=${NEW_API_VERSION:-v1.0.0-rc.46}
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

log "[3] 管理令牌（具名令牌，写进 user_access_tokens）"
psql_n() { docker compose exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -At -v ON_ERROR_STOP=1 -q'; }
if [ "$(echo "select count(*) from information_schema.tables where table_name = 'user_access_tokens';" | psql_n)" != 1 ]; then
  echo "  库里没有 user_access_tokens 表：new-api 低于 rc.41，用不了具名令牌，先升级" >&2
  exit 1
fi
# 权限只给平台要用的：开户与加减额度、读写配置（定价、一键登录）、读用量、读写和测试渠道（自动定价）
SCOPES='["user:read","user:write","option:read","option:write","log:read","channel:read","channel:operate","channel:write"]'
hash=$(printf '%s' "$NEWAPI_ADMIN_TOKEN" | sha256sum | cut -c1-64)
psql_n <<EOF
insert into user_access_tokens (user_id, name, token_hash, token_hint, scopes, expires_at, last_used_at, last_used_ip, created_at)
select 1, 'AIupOPC 平台服务', '$hash', '${NEWAPI_ADMIN_TOKEN: -4}', '$SCOPES', 0, 0, '', extract(epoch from now())::bigint
 where not exists (select 1 from user_access_tokens where token_hash = '$hash');
EOF
log "  已就绪（尾号 ${NEWAPI_ADMIN_TOKEN: -4}，不过期；平台、园区、校园后端重新部署后才换用它）"

if [ "${1:-}" = brand ]; then
  log "[4] 站点品牌"
  docker compose exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -q' < newapi-brand.sql
  log "  已写入 newapi-brand.sql（new-api 约一分钟内重新加载）"
  # 首页内容：HomePageContent 指向 park.aiupopc.cn/token-home.html，由 community-ui 容器从它挂载的 public 目录提供
  ui=$(docker inspect -f '{{range .Mounts}}{{if eq .Destination "/ui"}}{{.Source}}{{end}}{{end}}' aiupopc-community-ui 2>/dev/null || true)
  if [ -f token-home.html ] && [ -n "$ui" ] && [ -d "$ui/park" ]; then
    if ! cmp -s token-home.html "$ui/park/token-home.html"; then
      [ -f "$ui/park/token-home.html" ] && cp -p "$ui/park/token-home.html" "$ui/park/token-home.html.bak-$(date +%Y%m%d%H%M%S)"
      cp token-home.html "$ui/park/token-home.html"
      chmod 644 "$ui/park/token-home.html"
      log "  首页 token-home.html 已更新（$ui/park，旧文件已备份）"
    else
      log "  首页 token-home.html 无变化"
    fi
  else
    log "  没找到 community-ui 的 public 目录或 token-home.html，首页未更新"
  fi
fi

docker compose ps --format "table {{.Service}}\t{{.Status}}"
echo "TOKEN-DONE $(date +%T)"

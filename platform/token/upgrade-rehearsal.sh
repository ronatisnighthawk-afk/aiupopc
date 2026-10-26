#!/usr/bin/env bash
# Token 超市（new-api）升级演练：用最新的每小时备份，在隔离的临时容器里起目标版本，验证库迁移、新旧管理令牌、开户流程。不碰生产。
# 用法：bash /opt/aiupopc-platform/newapi/upgrade-rehearsal.sh v1.0.0-rc.46
#   需要同目录的 upgrade-check.py；目标镜像先 docker pull 好。
# 隔离：临时容器（rh-*）只连 --internal 网络 nap-rehearsal，出不了外网、碰不到生产容器；结束时（包括中途失败）全部删掉。
# 演练里给 root 写入一条具名管理令牌（只在临时库里），验证令牌指纹、权限范围的写法和正式升级时 deploy-token.sh 用的一致。
set -euo pipefail
VER=${1:?用法：upgrade-rehearsal.sh 目标版本，例如 v1.0.0-rc.46}
D=$(cd "$(dirname "$0")" && pwd)
NET=nap-rehearsal
C="rh-postgres rh-newapi"
log() { echo "$(date '+%T') $*"; }
fail() {
  echo "✗ $*" >&2
  if docker inspect rh-newapi > /dev/null 2>&1; then
    echo "—— rh-newapi 最后 40 行日志 ——" >&2
    docker logs --tail 40 rh-newapi >&2 2>&1 || true
  fi
  exit 1
}
remove() {
  docker rm -fv $C > /dev/null 2>&1 || true
  docker network rm $NET > /dev/null 2>&1 || true
}
trap remove EXIT
remove
[ -f "$D/upgrade-check.py" ] || fail "缺 $D/upgrade-check.py"
docker image inspect "calciumion/new-api:$VER" > /dev/null 2>&1 || fail "先 docker pull calciumion/new-api:$VER"
HD=$(ls -td /opt/backups/hourly/*/ | head -1)
[ -s "$HD/token-market.pgdump" ] || fail "没有每小时备份"
get() { grep -m1 "^$2=" "$1" | cut -d= -f2-; }
T=$D/.env
LEGACY=$(get /opt/aiupopc-platform/secrets.env NEWAPI_ADMIN_TOKEN)
wait_for() { # 描述 秒数 命令…
  local what=$1 n=$2
  shift 2
  for _ in $(seq "$n"); do "$@" > /dev/null 2>&1 && return 0; sleep 1; done
  fail "$what：等了 $n 秒还没好"
}

log "[1/5] 用 $(basename "$HD") 的备份起临时库"
docker network create --internal $NET > /dev/null
PGP=$(openssl rand -hex 16)
docker run -d --rm --name rh-postgres --network $NET --network-alias postgres \
  -e POSTGRES_USER=newapi -e POSTGRES_PASSWORD="$PGP" -e POSTGRES_DB=new-api postgres:18-alpine > /dev/null
wait_for "Postgres 启动" 90 docker exec rh-postgres pg_isready -h 127.0.0.1 -U newapi -d new-api
docker exec -i rh-postgres pg_restore -U newapi -d new-api --no-owner --exit-on-error < "$HD/token-market.pgdump"
psql_rh() { docker exec -i rh-postgres psql -U newapi -d new-api -At -v ON_ERROR_STOP=1 "$@"; }
log "  用户 $(psql_rh -c 'select count(*) from users') 个，渠道 $(psql_rh -c 'select count(*) from channels') 个"

log "[2/5] 起 $VER（库在启动时自动迁移）"
t0=$SECONDS
docker run -d --rm --name rh-newapi --network $NET --network-alias newapi \
  -e SQL_DSN="postgresql://newapi:$PGP@postgres:5432/new-api" \
  -e SESSION_SECRET="$(get "$T" SESSION_SECRET)" -e CRYPTO_SECRET="$(get "$T" CRYPTO_SECRET)" \
  -e TZ=Asia/Shanghai -e DEFAULT_LANGUAGE=zh-CN -e NODE_NAME=rehearsal \
  -v /app/logs -v /data \
  "calciumion/new-api:$VER" --log-dir /app/logs > /dev/null
# 和生产一样挂上 /app/logs、/data：rc.46 的镜像里已经没有 /app 目录，不挂载时 --log-dir /app/logs 会直接退出
wait_for "$VER 启动" 180 sh -c "docker exec rh-newapi wget -qO- http://localhost:3000/api/status | grep -q '\"success\":true'"
log "  $((SECONDS - t0)) 秒起来；日志里 error / panic：$(docker logs rh-newapi 2>&1 | grep -ciE 'panic|\[ERR|error' || true) 行"
docker logs rh-newapi 2>&1 | grep -iE 'panic|\[ERR' | head -5 || true
log "  oidc_id 列：$(psql_rh -c "select count(*) from information_schema.columns where table_name='users' and column_name='oidc_id'")；具名令牌表：$(psql_rh -c "select count(*) from information_schema.tables where table_name='user_access_tokens'")；旧令牌退役时间：$(date -d "@$(psql_rh -c "select value from options where key='LegacyAccessTokenRetireAt'")" '+%F %T' 2>/dev/null || echo 未设置)"

log "[3/5] 给 root 写入具名管理令牌（只在临时库）"
NEW="nap_$(openssl rand -base64 96 | tr -dc 'A-Za-z0-9' | head -c 43)"
HASH=$(printf '%s' "$NEW" | sha256sum | cut -c1-64)
SCOPES='["user:read","user:write","option:read","option:write","log:read","channel:read","channel:operate","channel:write"]'
psql_rh -c "insert into user_access_tokens (user_id, name, token_hash, token_hint, scopes, expires_at, last_used_at, last_used_ip, created_at)
  values (1, 'AIupOPC 平台服务', '$HASH', '${NEW: -4}', '$SCOPES', 0, 0, '', extract(epoch from now())::bigint)" > /dev/null

log "[4/5] 跑升级检查（旧令牌只读、具名令牌全部权限、开户全流程、渠道写入）"
docker run --rm --network $NET --entrypoint python -v "$D/upgrade-check.py:/check.py:ro" \
  -e BASE=http://newapi:3000 -e ADMIN_TOKEN="$NEW" -e LEGACY_TOKEN="$LEGACY" -e WRITES=1 \
  aiupopc/studio:latest /check.py || fail "升级检查没通过（见上）"

log "[5/5] 清理临时容器"
remove
trap - EXIT
log "演练通过：$VER 可以按同样的步骤正式升级"

#!/usr/bin/env bash
# Token 超市（new-api）正式升级：备份 → 升级并换上具名管理令牌 → 升级检查（含开户全流程），测试账号用完删掉。
# 用法：bash /opt/aiupopc-platform/newapi/upgrade-prod.sh v1.0.0-rc.46
#   之前：upgrade-rehearsal.sh 在临时容器里演练通过；目标镜像已 docker pull；同目录有新版 compose.yaml、deploy-token.sh、upgrade-check.py。
#   之后：重新部署平台、园区、校园后端（它们重新生成 .env 才换用新令牌；旧令牌 30 天内照常能用），再跑全部 e2e。
# 停机：只有 new-api 容器重建的几秒钟；数据库、Redis 不动。
#
# 回退（库已经被新版本迁移过，不能只换回旧镜像，要连库一起回退；升级之后的调用记录和余额变动会丢，回退前先核对）：
#   cd /opt/aiupopc-platform/newapi && docker compose stop new-api
#   docker exec -i newapi-postgres-1 pg_restore -U newapi -d new-api --clean --if-exists --no-owner < /opt/backups/pre-upgrade-<时间>-token.pgdump
#   docker exec newapi-redis-1 redis-cli FLUSHALL
#   把 .env 里的 NEW_API_VERSION 改回 v1.0.0-rc.37，docker compose up -d
#   三个后端若已换用新令牌：把 secrets.env 的 NEWAPI_ADMIN_TOKEN 改回 NEWAPI_ADMIN_TOKEN_LEGACY 的值，再重新部署它们
set -euo pipefail
VER=${1:?用法：upgrade-prod.sh 目标版本，例如 v1.0.0-rc.46}
P=/opt/aiupopc-platform
N=$P/newapi
log() { echo "$(date '+%T') $*"; }
fail() { echo "✗ $*" >&2; exit 1; }
for f in compose.yaml deploy-token.sh upgrade-check.py; do [ -f "$N/$f" ] || fail "缺 $N/$f"; done
docker image inspect "calciumion/new-api:$VER" > /dev/null 2>&1 || fail "先 docker pull calciumion/new-api:$VER"
grep -q 'DEFAULT_LANGUAGE' "$N/compose.yaml" || fail "$N/compose.yaml 还是旧版（没有 DEFAULT_LANGUAGE），先传新的上来"

STAMP=$(date +%Y%m%d-%H%M)
DUMP=/opt/backups/pre-upgrade-$STAMP-token.pgdump
log "[1/4] 备份"
bash /opt/backups/backup-hourly.sh | tail -2
docker exec newapi-postgres-1 pg_dump -U newapi -d new-api -Fc > "$DUMP"
docker exec -i newapi-postgres-1 pg_restore --list < "$DUMP" > /dev/null || fail "升级前的库备份校验不过"
chmod 600 "$DUMP"
cp -p "$N/.env" "$N/.env.pre-upgrade-$STAMP"
log "  升级前的库：$DUMP（$(du -h "$DUMP" | cut -f1)），回退步骤见本脚本开头"

log "[2/4] 升级到 $VER、换上具名管理令牌"
NEW_API_VERSION=$VER bash "$N/deploy-token.sh" | grep -v '^NAME\|^SERVICE' | sed 's/^/  /'
docker exec newapi-new-api-1 sh -c 'wget -qO- http://localhost:3000/api/status' | grep -o '"version":"[^"]*"' | sed 's/^/  运行中：/'

log "[3/4] 升级检查（管理令牌各项权限、开户全流程）"
get() { grep -m1 "^$1=" "$P/secrets.env" | cut -d= -f2-; }
set +e
docker run --rm --network edge --entrypoint python -v "$N/upgrade-check.py:/check.py:ro" \
  -e BASE=http://newapi:3000 -e ADMIN_TOKEN="$(get NEWAPI_ADMIN_TOKEN)" -e LEGACY_TOKEN="$(get NEWAPI_ADMIN_TOKEN_LEGACY)" \
  aiupopc/studio:latest /check.py | tee /tmp/upgrade-check.log
rc=${PIPESTATUS[0]}
set -e
uid=$(grep -m1 '^TEST_USER_ID=' /tmp/upgrade-check.log | cut -d= -f2)
rm -f /tmp/upgrade-check.log
if [[ "$uid" =~ ^[0-9]+$ ]] && [ "$uid" -gt 1 ]; then
  docker exec -i newapi-postgres-1 psql -U newapi -d new-api -At -v ON_ERROR_STOP=1 -q \
    <<< "delete from tokens where user_id = $uid; delete from users where id = $uid and username like 'aiprh%';"
  log "  测试账号 $uid 已删除"
fi
[ "$rc" = 0 ] || fail "升级检查没通过（见上）；需要回退的话按本脚本开头的步骤"

log "[4/4] 完成。接着重新部署平台、园区、校园后端（换用新令牌），再跑全部 e2e"

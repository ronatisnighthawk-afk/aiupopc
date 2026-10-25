#!/usr/bin/env bash
# 单点登录端到端测试（不花钱）：在 Redis 放一张一次性票据（等同于门户已登录的用户点了「进入 AIGC」），
# 走真实的换票、开户流程，再用拿到的会话查询账号信息。只打印非敏感字段；会话 Cookie 用完即删。
# 用法：bash sso-e2e.sh [park|edu|ai] [门户用户ID，默认 1761100000000000001 = 平台管理员]（ai = 公共 AI 平台，入口 ai-studio）
set -euo pipefail
EDITION=${1:-park}
TEST_UID=${2:-1761100000000000001}
case "$EDITION" in
  park) B=/opt/aiupopc; REDIS=redis; MYSQL=mysql; PREFIX=aiup ;;
  edu) B=/opt/aiupopc-campus; REDIS=campus-redis; MYSQL=campus-mysql; PREFIX=edu ;;
  ai) B=/opt/aiupopc-platform; REDIS=platform-redis; MYSQL=platform-mysql; PREFIX=aip ;;
  *) echo "版本只能是 park、edu 或 ai" >&2; exit 1 ;;
esac
set -a; . "$B/config.env"; set +a
S=https://${AIGC_HOST}
P=https://${PORTAL_HOST}
T=$(openssl rand -hex 24)
JAR=$(mktemp)
trap 'rm -f "$JAR"' EXIT
cd "$B/ruoyi"

echo "== [$EDITION] 门户接口的保护"
curl -s "$P/prod-api/portal/open/sso/exchange" -H 'Content-Type: application/json' -d '{"ticket":"x"}' \
  | python3 -c "import json,sys; d=json.load(sys.stdin); print('  不带密钥换票:', d.get('code'), d.get('msg'))"
curl -s "$P/prod-api/portal/user/token" \
  | python3 -c "import json,sys; d=json.load(sys.stdin); print('  未登录查令牌:', d.get('code'), d.get('msg'))"

echo "== 换票登录（用户 $TEST_UID）"
docker compose exec -T "$REDIS" sh -c "redis-cli -a \"\$REDIS_PASSWORD\" --no-auth-warning SET portal:sso:ticket:$T $TEST_UID EX 120" < /dev/null > /dev/null
curl -s -o /dev/null -c "$JAR" -w "  HTTP %{http_code} -> %{redirect_url}\n" "$S/auth/callback?ticket=$T&next=/create"
grep -q aiup_studio "$JAR" && echo "  会话 Cookie 已签发" || echo "  没有拿到会话 Cookie"
echo "== 同一张票据再用一次（应失败）"
curl -s -o /dev/null -w "  HTTP %{http_code} -> %{redirect_url}\n" "$S/auth/callback?ticket=$T&next=/create"

echo "== 登录后的接口"
curl -s -b "$JAR" "$S/api/me" | python3 -c "
import json, sys
d = json.load(sys.stdin)
print('  /api/me:', {k: d.get(k) for k in ('nickname', 'admin', 'settled', 'edition', 'balance', 'balance_error', 'counts')})"
curl -s -b "$JAR" "$S/api/models" | python3 -c "
import json, sys
d = json.load(sys.stdin)
print('  /api/models:', [(m['label'], m['available']) for m in d['models']])"
curl -s -b "$JAR" "$S/api/usage" | python3 -c "
import json, sys
d = json.load(sys.stdin)
print('  /api/usage: rows', len(d.get('rows') or []), d.get('detail', ''))"
curl -s -o /dev/null -w "  未登录 /api/me: HTTP %{http_code}\n" "$S/api/me"
curl -s "$S/api/site" | python3 -c "import json,sys; print('  /api/site:', json.load(sys.stdin))"

echo "== 门户侧账号记录"
docker compose exec -T "$MYSQL" sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot -N ry-vue -e "select user_id, newapi_user_id, newapi_username, length(token_key_enc) > 0 as has_key, trial_quota, create_time from portal_newapi_account"' < /dev/null
echo "== Token 平台侧（前缀 $PREFIX）"
docker exec -i newapi-postgres-1 psql -U newapi -d new-api -At -F " | " -c \
  "select u.id, u.username, u.role, u.status, u.quota, (select count(*) from tokens t where t.user_id = u.id and t.deleted_at is null) as tokens from users u where u.username like '${PREFIX}%'" < /dev/null

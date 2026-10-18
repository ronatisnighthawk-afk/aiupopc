#!/usr/bin/env bash
# 短剧工坊的模型统一走 Token 超市。可重复执行。
#  1. 在 Token 超市（new-api）给短剧工坊开专用账号 aidrama 和令牌（初始余额 0，充多少由运营决定）
#  2. AID 里火山方舟、通义、DeepSeek 三家的接口地址指向火山方舟兼容层（ark-bridge），密钥填这个令牌
#  3. 只保留 Token 超市里有的模型：Seedance 2.0/2.0 Fast/2.0 Mini/2.5、DeepSeek V4 Pro/Flash、通义（改用 3.8）；
#     其余没有接入的模型先停用，免得用户选到用不了的
set -euo pipefail
A=/opt/aid
cd "$A"
log() { echo "$(date +%T) $*"; }

NEWAPI_ADMIN_TOKEN=$(grep '^NEWAPI_ADMIN_TOKEN=' /opt/aiupopc/secrets.env | cut -d= -f2- || true)
[ -n "$NEWAPI_ADMIN_TOKEN" ] || { echo "没有找到 Token 超市管理令牌（/opt/aiupopc/secrets.env）" >&2; exit 1; }

log "[1] Token 超市专用账号与令牌"
if ! grep -q '^AID_NEWAPI_KEY=' secrets.env; then
  # 在兼容层容器里调用（它在 edge 网络上，能直连 newapi:3000）；令牌只写进 secrets.env，不打印
  key=$(docker compose exec -T -e ADMIN_TOKEN="$NEWAPI_ADMIN_TOKEN" ark-bridge python - <<'PY'
import os, secrets, string
import httpx

base = "http://newapi:3000"
admin = {"Authorization": "Bearer " + os.environ["ADMIN_TOKEN"], "New-Api-User": "1"}
username, token_name = "aidrama", "aid-drama"
password = "".join(secrets.choice(string.ascii_letters + string.digits) for _ in range(20))

def ok(resp):
    data = resp.json()
    if not data.get("success"):
        raise SystemExit("new-api: %s" % data.get("message"))
    return data.get("data")

def find_user():
    data = ok(httpx.get(base + "/api/user/search?p=1&page_size=100&keyword=" + username, headers=admin))
    items = data.get("items") if isinstance(data, dict) else data
    for row in items or []:
        if row.get("username") == username:
            return row["id"]
    return None

uid = find_user()
if uid is None:
    ok(httpx.post(base + "/api/user/", headers=admin,
                  json={"username": username, "password": password, "display_name": "AI 短剧工坊"}))
    uid = find_user()
else:
    user = ok(httpx.get(base + "/api/user/%d" % uid, headers=admin))
    user.update({"id": uid, "password": password})
    ok(httpx.put(base + "/api/user/", headers=admin, json=user))
login = ok(httpx.post(base + "/api/user/login", json={"username": username, "password": password}))
mine = {"Authorization": "Bearer " + login["access_token"], "New-Api-User": str(uid)}
ok(httpx.post(base + "/api/token/", headers=mine,
              json={"name": token_name, "remain_quota": 0, "unlimited_quota": True, "expired_time": -1}))
tokens = ok(httpx.get(base + "/api/token/?p=1&page_size=100", headers=mine))
items = tokens.get("items") if isinstance(tokens, dict) else tokens
tid = max(t["id"] for t in items if t.get("name") == token_name)
key = ok(httpx.post(base + "/api/token/%d/key" % tid, headers=mine, json={}))["key"]
print(key if key.startswith("sk-") else "sk-" + key)
PY
)
  [ -n "$key" ] || { echo "令牌创建失败" >&2; exit 1; }
  ( umask 077; echo "AID_NEWAPI_KEY=${key}" >> secrets.env )
  log "  已开通账号 aidrama 并创建令牌（写入 secrets.env）"
else
  log "  已有令牌，沿用"
fi
set -a; . ./secrets.env; set +a

log "[2] AID 模型配置"
docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot --default-character-set=utf8mb4 aid' <<SQL
-- 三家供应商指向兼容层，密钥用 Token 超市令牌
update aid_ai_provider set base_url = 'http://ark-bridge:8080', api_key = '${AID_NEWAPI_KEY}', status = '0' where provider_code = 'volcengine';
update aid_ai_provider set base_url = 'http://ark-bridge:8080', api_key = '${AID_NEWAPI_KEY}', status = '0' where provider_code = 'dashscope';
update aid_ai_provider set base_url = 'http://ark-bridge:8080/v1', api_key = '${AID_NEWAPI_KEY}', status = '0' where provider_code = 'deepseek';

-- 先停用全部模型，再只启用 Token 超市里有的
update aid_ai_model set status = '1';
update aid_ai_model set status = '0' where model_code in (
  'doubao-seedance-2.0', 'doubao-seedance-2.0-fast', 'doubao-seedance-2.0-mini', 'doubao-seedance-2.5',
  'doubao-seedance-2.5-text', 'doubao-seedance-2.5-first-frame', 'doubao-seedance-2.5-first-last-frame', 'doubao-seedance-2.5-reference',
  'deepseek-v4-pro', 'deepseek-flash', 'qwen3.7-max', 'qwen3.7-plus');
-- 通义：Token 超市里接的是 3.8 版
update aid_ai_model set real_model_code = 'qwen3.8-max-0902' where model_code = 'qwen3.7-max';
update aid_ai_model set real_model_code = 'qwen3.8-flash' where model_code = 'qwen3.7-plus';
select model_type, group_concat(model_code order by model_code separator ', ') as enabled_models
  from aid_ai_model where status = '0' group by model_type;
SQL

log "[3] 重启服务端，加载新配置"
docker compose restart aid-server > /dev/null
for _ in $(seq 1 60); do
  [ "$(docker inspect -f '{{.State.Health.Status}}' "$(docker compose ps -q aid-server)")" = healthy ] && break
  sleep 5
done
log "  服务端：$(docker inspect -f '{{.State.Health.Status}}' "$(docker compose ps -q aid-server)")"
echo "MODELS-DONE $(date +%T)"

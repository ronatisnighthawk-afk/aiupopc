#!/usr/bin/env bash
# 备份恢复演练：用异地加密备份在隔离的临时容器里恢复平台层两个库，再把两个后端各起一份连上去，确认备份真能用。
#   公共 AI 平台库（MySQL）和 Token 超市库（Postgres）取自每小时包；配置和密钥（configs.tgz）取自每日包；
#   每日包里园区版、校园版、AIGC 的库只做完整性检查。
# 用法：bash restore-drill.sh <hourly-….tar.enc> <daily-….tar.enc> [口令文件，默认 /root/.offsite-pass]
#   加密包从北京服务器取，步骤见《AIupOPC 部署与平台总结》「备份恢复」。
# 和真实恢复走同一条路：Token 超市先在空库上起一次（像新机器刚部署完），再用 pg_restore --clean 覆盖回去。
# 隔离：临时容器（drill-*）只连 --internal 网络 drill-net，出不了外网、碰不到生产容器；对生产库只做只读的逐表计数。
#   结束时（包括中途失败）删掉临时容器、数据卷和解出来的文件。
# 后端用本机现有的生产镜像（aiupopc-platform/server、calciumion/new-api）；整机重建时镜像由各部署脚本重新构建。
set -euo pipefail
USAGE="用法：restore-drill.sh hourly包 daily包 [口令文件]"
HOURLY=${1:?$USAGE}
DAILY=${2:?$USAGE}
PASS=${3:-/root/.offsite-pass}
NET=drill-net
C="drill-mysql drill-redis drill-platform drill-postgres drill-newapi"
log() { echo "$(date '+%T') $*"; }
fail() { echo "✗ $*" >&2; exit 1; }
remove_drill() {
  docker rm -fv $C > /dev/null 2>&1 || true
  docker network rm $NET > /dev/null 2>&1 || true
}
W=$(mktemp -d /root/restore-drill.XXXXXX)
chmod 700 "$W"
trap 'remove_drill; rm -rf "$W"' EXIT
remove_drill
VOLS_BEFORE=$(docker volume ls -q | wc -l)

wait_for() { # 描述 秒数 命令…
  local what=$1 n=$2
  shift 2
  for _ in $(seq "$n"); do "$@" > /dev/null 2>&1 && return 0; sleep 1; done
  fail "$what：等了 $n 秒还没好"
}
mysql_drill() { docker exec -i -e MYSQL_PWD="$DBP" drill-mysql mysql -uroot -N --default-character-set=utf8mb4 "$@"; }
mysql_prod() { (cd /opt/aiupopc-platform/ruoyi && docker compose exec -T platform-mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot -N --default-character-set=utf8mb4 ry-vue'); }
psql_drill() { docker exec -i drill-postgres psql -U newapi -d new-api -At -v ON_ERROR_STOP=1 "$@"; }
psql_prod() { docker exec -i newapi-postgres-1 psql -U newapi -d new-api -At -v ON_ERROR_STOP=1 "$@"; }
newapi_status() { docker exec drill-newapi wget -qO- http://localhost:3000/api/status; }

log "[1/6] 解密并检查备份文件"
mkdir "$W/hourly" "$W/daily" "$W/configs"
openssl enc -d -aes-256-cbc -pbkdf2 -iter 200000 -pass "file:$PASS" -in "$HOURLY" | tar -C "$W/hourly" -x \
  || fail "$HOURLY 解不开（口令不对或文件损坏）"
openssl enc -d -aes-256-cbc -pbkdf2 -iter 200000 -pass "file:$PASS" -in "$DAILY" | tar -C "$W/daily" -x \
  || fail "$DAILY 解不开（口令不对或文件损坏）"
HD=$(find "$W/hourly" -mindepth 1 -maxdepth 1 -type d | head -1)
DD=$(find "$W/daily" -mindepth 1 -maxdepth 1 -type d | head -1)
[ -n "$HD" ] && [ -n "$DD" ] || fail "包里没有备份目录"
for f in "$HD/ai-platform.sql.gz" "$DD"/park-portal.sql.gz "$DD"/edu-portal.sql.gz "$DD"/ai-platform.sql.gz "$DD"/configs.tgz; do
  gzip -t "$f" || fail "$f 损坏"
done
for f in "$HD/token-market.pgdump" "$DD/token-market.pgdump"; do
  docker run --rm -i --network none postgres:18-alpine pg_restore --list < "$f" > /dev/null || fail "$f 损坏"
done
python3 - "$DD/aigc-studio.db" << 'EOF' || fail "aigc-studio.db 损坏"
import sqlite3, sys
db = sqlite3.connect(f"file:{sys.argv[1]}?mode=ro", uri=True)
assert db.execute("pragma integrity_check").fetchone()[0] == "ok"
EOF
tar -C "$W/configs" -xzf "$DD/configs.tgz"
E=$W/configs/opt/aiupopc-platform/ruoyi/.env
T=$W/configs/opt/aiupopc-platform/newapi/.env
[ -f "$E" ] && [ -f "$T" ] || fail "configs.tgz 里缺平台层的 .env"
for k in API_RESPONSE_PUBLIC_KEY API_REQUEST_PRIVATE_KEY JWT_SECRET NEWAPI_ADMIN_TOKEN NEWAPI_ACCOUNT_SECRET SSO_SECRET PLATFORM_PARK_SECRET PLATFORM_EDU_SECRET; do
  grep -q "^$k=." "$E" || fail "备份的 AI 平台 .env 里缺 $k"
done
for k in NEW_API_VERSION SESSION_SECRET CRYPTO_SECRET; do
  grep -q "^$k=." "$T" || fail "备份的 Token 超市 .env 里缺 $k"
done
get() { grep -m1 "^$2=" "$1" | cut -d= -f2-; } # .env 键（上面已确认都在）
BACKUP_AT=$(date -r "$HD/ai-platform.sql.gz" '+%F %T')
log "  通过：每小时包（$BACKUP_AT）两个库、每日包五个库和配置都完好"

log "[2/6] 起临时数据库（隔离网络 $NET）"
docker network create --internal $NET > /dev/null
DBP=$(openssl rand -hex 16)
docker run -d --rm --name drill-mysql --network $NET --network-alias platform-mysql \
  -e TZ=Asia/Shanghai -e LANG=C.UTF-8 -e MYSQL_ROOT_PASSWORD="$DBP" -e MYSQL_DATABASE=ry-vue mysql:8.4 \
  --character-set-server=utf8mb4 --collation-server=utf8mb4_general_ci --explicit_defaults_for_timestamp=true \
  --lower_case_table_names=1 --performance-schema=OFF --innodb-buffer-pool-size=128M > /dev/null
docker run -d --rm --name drill-postgres --network $NET --network-alias postgres \
  -e TZ=Asia/Shanghai -e POSTGRES_USER=newapi -e POSTGRES_PASSWORD="$DBP" -e POSTGRES_DB=new-api postgres:18-alpine > /dev/null
# 只认 TCP：两个镜像初始化时都会先起一个只听本地套接字的临时实例
wait_for "MySQL 启动" 180 docker exec drill-mysql mysqladmin ping -h 127.0.0.1 -uroot -p"$DBP" --silent
wait_for "Postgres 启动" 90 docker exec drill-postgres pg_isready -h 127.0.0.1 -U newapi -d new-api

NEWAPI_IMAGE=calciumion/new-api:$(get "$T" NEW_API_VERSION)
start_newapi() {
  docker run -d --rm --name drill-newapi --network $NET --network-alias newapi \
    -e SQL_DSN="postgresql://newapi:$DBP@postgres:5432/new-api" \
    -e SESSION_SECRET="$(get "$T" SESSION_SECRET)" -e CRYPTO_SECRET="$(get "$T" CRYPTO_SECRET)" \
    -e TZ=Asia/Shanghai -e NODE_NAME=drill "$NEWAPI_IMAGE" > /dev/null # 不带 --log-dir：生产那个目录是挂载卷，这里没有
  wait_for "Token 超市启动" 120 sh -c "docker exec drill-newapi wget -qO- http://localhost:3000/api/status | grep -q '\"success\":true'"
}
log "  Token 超市先在空库上起一次，建好空表（新机器上 deploy-token.sh 跑完就是这个状态）"
start_newapi
docker rm -fv drill-newapi > /dev/null

log "[3/6] 导入"
t0=$SECONDS
gunzip -c "$HD/ai-platform.sql.gz" | mysql_drill
log "  AI 平台库：$((SECONDS - t0)) 秒"
t0=$SECONDS
docker exec -i drill-postgres pg_restore -U newapi -d new-api --clean --if-exists --no-owner --exit-on-error < "$HD/token-market.pgdump"
log "  Token 超市库（pg_restore --clean 覆盖空表）：$((SECONDS - t0)) 秒"

log "[4/6] 和生产库逐表比行数（生产只读）"
# 表名清单 → 每张表一句 count(*)，输出「表名|行数」；生产只数生产有的表，恢复库只数两边都有的表，
# 生产有而恢复库没有的表由 compare 报缺表
csort() { LC_ALL=C sort -t '|' -k1,1; }
compare() { # 名称 恢复库计数 生产计数
  local name=$1 a=$2 b=$3 same missing
  same=$(LC_ALL=C join -t '|' "$a" "$b" | awk -F'|' '$2 == $3' | wc -l)
  missing=$(LC_ALL=C join -t '|' -v 2 "$a" "$b" | cut -d'|' -f1 | tr '\n' ' ')
  log "  $name：生产 $(wc -l < "$b") 张表，恢复库里有 $(wc -l < "$a") 张，其中 $same 张行数和生产完全一致"
  [ -z "$missing" ] || fail "$name 恢复出来缺表：$missing"
  LC_ALL=C join -t '|' "$a" "$b" | awk -F'|' '$2 != $3 { printf "    %s：备份 %s 行，生产现在 %s 行\n", $1, $2, $3 }'
}
MT="select table_name from information_schema.tables where table_schema='ry-vue' and table_type='BASE TABLE' order by 1"
mysql_drill -e "$MT" > "$W/mt"
mysql_prod <<< "$MT" > "$W/mt-prod"
[ -s "$W/mt" ] || fail "恢复出来的 AI 平台库是空的"
mcount() { sed 's/.*/select concat(\x27&|\x27, count(*)) from `&`;/'; }
mcount < "$W/mt-prod" > "$W/mcount.sql"
grep -Fxf "$W/mt" "$W/mt-prod" | mcount > "$W/mcount-common.sql"
mysql_drill ry-vue < "$W/mcount-common.sql" | csort > "$W/m-drill"
mysql_prod < "$W/mcount.sql" | csort > "$W/m-prod"
compare "AI 平台库" "$W/m-drill" "$W/m-prod"

PT="select tablename from pg_tables where schemaname='public' order by 1"
psql_drill -c "$PT" > "$W/pt"
psql_prod -c "$PT" > "$W/pt-prod"
[ -s "$W/pt" ] || fail "恢复出来的 Token 超市库是空的"
pcount() { sed 's/.*/select \x27&|\x27 || count(*) from "&";/'; }
pcount < "$W/pt-prod" > "$W/pcount.sql"
grep -Fxf "$W/pt" "$W/pt-prod" | pcount > "$W/pcount-common.sql"
psql_drill < "$W/pcount-common.sql" | csort > "$W/p-drill"
psql_prod < "$W/pcount.sql" | csort > "$W/p-prod"
compare "Token 超市库" "$W/p-drill" "$W/p-prod"
BAL="select count(*) || ' 个用户，余额合计 ' || coalesce(sum(quota), 0) || '，已用合计 ' || coalesce(sum(used_quota), 0) from users where deleted_at is null"
log "  Token 超市账户：备份 $(psql_drill -c "$BAL")"
log "                  生产 $(psql_prod -c "$BAL")"

log "[5/6] 用恢复出来的库起两个后端"
start_newapi
RP=$(openssl rand -hex 16)
docker run -d --rm --name drill-redis --network $NET --network-alias platform-redis redis:8-alpine \
  redis-server --requirepass "$RP" > /dev/null
# 和生产 compose 一样的配置，密钥用每日包 configs.tgz 里备份的原值；短信强制测试模式
SAJ=$(PUB=$(get "$E" API_RESPONSE_PUBLIC_KEY) PRIV=$(get "$E" API_REQUEST_PRIVATE_KEY) JWT=$(get "$E" JWT_SECRET) \
  NAT=$(get "$E" NEWAPI_ADMIN_TOKEN) NAS=$(get "$E" NEWAPI_ACCOUNT_SECRET) SSO=$(get "$E" SSO_SECRET) \
  PPS=$(get "$E" PLATFORM_PARK_SECRET) PES=$(get "$E" PLATFORM_EDU_SECRET) python3 -c '
import json, os
e = os.environ
print(json.dumps({
  "api-decrypt": {"publicKey": e["PUB"], "privateKey": e["PRIV"]},
  "sa-token": {"jwt-secret-key": e["JWT"]},
  "springdoc": {"api-docs": {"enabled": False}},
  "portal": {
    "newapi": {"base-url": "http://newapi:3000", "usd-to-cny": 6.8, "admin-user-id": 1, "admin-token": e["NAT"],
               "account-secret": e["NAS"], "username-prefix": "aip", "token-name": "AIupOPC AI 平台"},
    "sso": {"secret": e["SSO"]},
    "platform": {"client-secrets": "park=%s,edu=%s" % (e["PPS"], e["PES"])},
    "sms": {"mock": True}}}, ensure_ascii=False))')
docker run -d --rm --name drill-platform --network $NET \
  -e TZ=Asia/Shanghai \
  -e JAVA_OPTS="-XX:-UseZGC -XX:+UseSerialGC -Xms128m -Xmx640m -XX:MaxMetaspaceSize=256m -XX:+ExitOnOutOfMemoryError" \
  -e SPRING_DATASOURCE_DYNAMIC_DATASOURCE_MASTER_URL="jdbc:mysql://platform-mysql:3306/ry-vue?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=false&serverTimezone=GMT%2B8&autoReconnect=true&rewriteBatchedStatements=true&allowPublicKeyRetrieval=true&nullCatalogMeansCurrent=true" \
  -e SPRING_DATASOURCE_DYNAMIC_DATASOURCE_MASTER_USERNAME=root \
  -e SPRING_DATASOURCE_DYNAMIC_DATASOURCE_MASTER_PASSWORD="$DBP" \
  -e SPRING_DATA_REDIS_HOST=platform-redis -e SPRING_DATA_REDIS_PASSWORD="$RP" \
  -e SPRING_APPLICATION_JSON="$SAJ" aiupopc-platform/server > /dev/null
t0=$SECONDS
wait_for "AI 平台后端启动" 300 docker exec drill-platform curl -sf http://localhost:8080/auth/code
log "  AI 平台后端：$((SECONDS - t0)) 秒起来"

log "[6/6] 验证两个后端读得到恢复的数据"
newapi_status | python3 -c '
import json, sys
d = json.load(sys.stdin)["data"]
print("  Token 超市 /api/status：站点名「%s」，版本 %s" % (d.get("system_name"), d.get("version")))'
docker exec drill-newapi wget -qO- http://localhost:3000/api/pricing | python3 -c '
import json, sys
d = json.load(sys.stdin)
assert d.get("success"), d
print("  Token 超市 /api/pricing：%d 个在售模型" % len(d["data"]))' || log "  （Token 超市 /api/pricing 没取到，不影响结论：数据已逐表核对）"
docker exec drill-platform curl -sf http://localhost:8080/portal/open/model/list | python3 -c '
import json, sys
d = json.load(sys.stdin)
assert d.get("code") == 200, d
print("  AI 平台 /portal/open/model/list：%d 个上架模型" % len(d["data"]))'
docker exec drill-platform curl -sf http://localhost:8080/auth/code | python3 -c '
import json, sys
d = json.load(sys.stdin)
assert d.get("code") == 200, d
print("  AI 平台 /auth/code：正常（限流和验证码都走 Redis）")'
errs=$(docker logs drill-platform 2>&1 | grep -c ' ERROR ' || true)
log "  AI 平台启动日志里 ERROR $errs 条"

remove_drill
rm -rf "$W"
trap - EXIT
left=$(docker ps -aq --filter name=drill- | wc -l)
[ "$left" = 0 ] && [ "$(docker volume ls -q | wc -l)" = "$VOLS_BEFORE" ] || fail "临时容器或数据卷没删干净，查 docker ps -a / docker volume ls"
log "演练通过：备份时间 $BACKUP_AT（距今 $(( ($(date +%s) - $(date -d "$BACKUP_AT" +%s)) / 60 )) 分钟）。临时容器、数据卷、解出来的文件都已删除"

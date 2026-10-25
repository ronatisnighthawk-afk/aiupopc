#!/usr/bin/env bash
# AIupOPC 每小时备份（cron：每小时第 15 分钟，见 /etc/cron.d/aiupopc-hourly）。
#   只备平台层最要紧的两个库：公共 AI 平台（MySQL：账号、兑换码、咨询线索）、Token 超市（Postgres：余额、令牌、调用记录）；
#   保留 48 小时。其余数据仍由每天 03:30 的 backup-daily.sh 备份。
# 备份完把本机的每日、每周、每小时备份加密同步到北京服务器（offsite-sync.sh）。
set -euo pipefail
R=/opt/backups
H=$R/hourly/$(date +%F-%H)
mkdir -p "$H"
chmod 700 "$R/hourly"
log() { echo "$(date '+%F %T') $*"; }

(cd /opt/aiupopc-platform/ruoyi && docker compose exec -T platform-mysql sh -c \
  'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump -uroot --single-transaction --routines --triggers --default-character-set=utf8mb4 --databases ry-vue' < /dev/null) \
  | gzip > "$H/ai-platform.sql.gz"
gzip -t "$H/ai-platform.sql.gz"
docker exec newapi-postgres-1 pg_dump -U newapi -d new-api -Fc > "$H/token-market.pgdump"
docker exec -i newapi-postgres-1 pg_restore --list < "$H/token-market.pgdump" > /dev/null
chmod -R go-rwx "$H"
find "$R/hourly" -mindepth 1 -maxdepth 1 -type d -mmin +2880 -exec rm -rf {} +
log "每小时备份：$(du -sh "$H" | cut -f1) → $H"

bash "$R/offsite-sync.sh"

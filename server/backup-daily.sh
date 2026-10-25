#!/usr/bin/env bash
# AIupOPC 每日数据备份（cron：每天 03:30，见 /etc/cron.d/aiupopc-backup）。
#   数据库：门户层 园区版、校园版（MySQL）；平台层 公共 AI 平台（MySQL）、Token 超市（Postgres）；工具层 AIGC（SQLite）
#   文件：AIGC 作品与素材（增量镜像到 /opt/backups/studio-files，不随删随丢）
#   配置：各层的 config.env / secrets.env / ACCESS.txt / compose / Caddyfile / 品牌首页
# 保留：每日 7 份；每周日的一份另存 weekly，保留 4 周；清理停用服务前打的归档 retired-*（tgz 与说明）保留 30 天。
# 每次备份都会校验文件完整性。
# 注意：备份在同一台服务器上，防误删、防数据损坏，但防不了整台服务器丢失——请同时开启阿里云自动快照。
set -euo pipefail
R=/opt/backups
DAY=$(date +%F)
D=$R/daily/$DAY
mkdir -p "$D" "$R/weekly" "$R/studio-files"
chmod 700 "$R" "$R/daily" "$R/weekly"
log() { echo "$(date '+%F %T') $*"; }

mysql_dump() { # 名称 compose目录 服务名
  local name=$1 dir=$2 svc=$3 dbs
  dbs=$(cd "$dir" && docker compose exec -T "$svc" sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot -N -e "show databases"' < /dev/null \
        | grep -vxE 'information_schema|performance_schema|mysql|sys' | tr '\n' ' ')
  (cd "$dir" && docker compose exec -T "$svc" sh -c "MYSQL_PWD=\"\$MYSQL_ROOT_PASSWORD\" exec mysqldump -uroot --single-transaction --routines --triggers --default-character-set=utf8mb4 --databases $dbs" < /dev/null) \
    | gzip > "$D/$name.sql.gz"
  gzip -t "$D/$name.sql.gz"
  log "  $name：$(du -h "$D/$name.sql.gz" | cut -f1)（$dbs）"
}

log "开始备份 → $D"
mysql_dump park-portal /opt/aiupopc/ruoyi mysql
mysql_dump edu-portal /opt/aiupopc-campus/ruoyi campus-mysql
mysql_dump ai-platform /opt/aiupopc-platform/ruoyi platform-mysql

docker exec newapi-postgres-1 pg_dump -U newapi -d new-api -Fc > "$D/token-market.pgdump"
docker exec -i newapi-postgres-1 pg_restore --list < "$D/token-market.pgdump" > /dev/null
log "  token-market：$(du -h "$D/token-market.pgdump" | cut -f1)"

# SQLite 在线备份（不停服务），再做完整性检查
docker exec aigc-studio-1 python -c "
import sqlite3
src = sqlite3.connect('/app/data/studio.db'); dst = sqlite3.connect('/app/data/.backup.db')
src.backup(dst); assert dst.execute('pragma integrity_check').fetchone()[0] == 'ok'; dst.close()"
docker cp aigc-studio-1:/app/data/.backup.db "$D/aigc-studio.db" > /dev/null
docker exec aigc-studio-1 rm -f /app/data/.backup.db
log "  aigc-studio.db：$(du -h "$D/aigc-studio.db" | cut -f1)"

STUDIO_VOL=$(docker volume inspect -f '{{.Mountpoint}}' aigc_studio_data)
rsync -a "$STUDIO_VOL/files/" "$R/studio-files/"
log "  AIGC 作品文件（增量镜像）：$(du -sh "$R/studio-files" | cut -f1)"

tar -C / --ignore-failed-read -czf "$D/configs.tgz" \
  opt/aiupopc/config.env opt/aiupopc/secrets.env opt/aiupopc/ACCESS.txt \
  opt/aiupopc/ruoyi/compose.yaml opt/aiupopc/ruoyi/.env \
  opt/aiupopc-platform/config.env opt/aiupopc-platform/secrets.env \
  opt/aiupopc-platform/ruoyi/compose.yaml opt/aiupopc-platform/ruoyi/.env opt/aiupopc-platform/newapi opt/aiupopc-platform/pricing \
  opt/aiupopc-tools/secrets.env opt/aiupopc-tools/aigc/compose.yaml opt/aiupopc-tools/aigc/.env \
  opt/aiupopc-campus/config.env opt/aiupopc-campus/secrets.env opt/aiupopc-campus/ACCESS.txt \
  opt/aiupopc-campus/ruoyi/compose.yaml opt/aiupopc-campus/ruoyi/.env \
  opt/aiupopc-home opt/edge/caddy/Caddyfile opt/edge/caddy/compose.yaml opt/edge/caddy/guards 2> /dev/null || true
gzip -t "$D/configs.tgz"
log "  configs.tgz：$(du -h "$D/configs.tgz" | cut -f1)"

chmod -R go-rwx "$D"
if [ "$(date +%u)" = 7 ]; then
  rm -rf "$R/weekly/$DAY" && cp -al "$D" "$R/weekly/$DAY"
  log "  周日：另存 weekly/$DAY"
fi
find "$R/daily" -mindepth 1 -maxdepth 1 -type d -mtime +6 -exec rm -rf {} +
find "$R/weekly" -mindepth 1 -maxdepth 1 -type d -mtime +27 -exec rm -rf {} +
find "$R" -maxdepth 1 -type f -name 'retired-*' -mtime +30 -exec rm -f {} +

{ echo "time=$(date '+%F %T')"; echo "dir=$D"; echo "size=$(du -sh "$D" | cut -f1)"; } > "$R/LAST_BACKUP"
log "完成：$(du -sh "$D" | cut -f1)，磁盘剩余 $(df -h / | awk 'NR==2{print $4}')"

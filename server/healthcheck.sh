#!/usr/bin/env bash
# 健康检查（cron：每 2 分钟，见 /etc/cron.d/aiupopc-health），结果写到 https://aiupopc.cn/status.json，
# 阿里云云监控按关键字 "ok": true 探测它，任何一项不正常就告警。另外建议直接监控 https://ai.aiupopc.cn/（整机宕机时 status.json 也打不开，同样会告警）。
# 检查：各站点与接口、容器有没有退出或不健康、每日 / 每小时 / 异地备份是否按时、磁盘与内存余量。
# 对外只给每一项的名字和是否正常，不带细节；状态变化时把细节写进 /opt/backups/health.log。
set -uo pipefail
OUT=/opt/aiupopc-home/site/status.json
STATE=/opt/backups/.health-state
failed=()

url_ok() { # 名称 地址 期望的响应片段
  local body
  body=$(curl -s --max-time 15 "$2") && [[ "$body" == *"$3"* ]] || failed+=("$1")
}
url_ok ai-platform https://ai.aiupopc.cn/prod-api/portal/open/model/list '"code":200'
url_ok token https://api.aiupopc.cn/api/status '"success":true'
# 门户查首页接口：它由门户自己的后端返回（模型、算力、智能体目录 10-26 起由门户 nginx 转给平台，查不到门户后端）
url_ok park https://park.aiupopc.cn/prod-api/portal/open/home '"code":200'
url_ok edu https://edu.aiupopc.cn/prod-api/portal/open/home '"code":200'
url_ok aigc https://ai-studio.aiupopc.cn/api/site '"edition"'
url_ok home https://aiupopc.cn/ '<html'
# 后台有门禁，401 说明网关和后台都在
for host in park-ops edu-ops ai-ops; do
  [ "$(curl -s -o /dev/null -w '%{http_code}' --max-time 15 "https://$host.aiupopc.cn/")" = 401 ] || failed+=("$host")
done

bad=$(docker ps -a --format '{{.Names}} {{.Status}}' | grep -E 'Exited|unhealthy|Restarting' | awk '{print $1}' | tr '\n' ' ')
[ -z "$bad" ] || failed+=("containers")

age_min() { # 文件或目录 → 距今分钟数（不存在为很大）
  [ -e "$1" ] && echo $(( ($(date +%s) - $(stat -c %Y "$1")) / 60 )) || echo 999999
}
[ "$(age_min /opt/backups/LAST_BACKUP)" -lt 1560 ] || failed+=("backup-daily")
latest_hourly=$(ls -td /opt/backups/hourly/*/ 2>/dev/null | head -1)
[ -n "$latest_hourly" ] && [ "$(age_min "$latest_hourly")" -lt 130 ] || failed+=("backup-hourly")
[ "$(age_min /opt/backups/LAST_OFFSITE)" -lt 130 ] || failed+=("backup-offsite")

disk=$(df --output=pcent / | tail -1 | tr -dc 0-9)
[ "$disk" -lt 85 ] || failed+=("disk")
mem=$(free -m | awk 'NR==2{print $7}')
[ "$mem" -gt 400 ] || failed+=("memory")

ok=true
[ ${#failed[@]} -eq 0 ] || ok=false
list=""
[ ${#failed[@]} -eq 0 ] || list=$(printf '"%s",' "${failed[@]}")
printf '{"ok": %s, "checked_at": "%s", "failed": [%s]}\n' "$ok" "$(date '+%F %T')" "${list%,}" > "$OUT.tmp"
chmod 644 "$OUT.tmp"
mv -f "$OUT.tmp" "$OUT"

# 状态变化时记日志（带细节，只在服务器上）
now="$ok ${failed[*]:-}"
if [ "$now" != "$(cat "$STATE" 2>/dev/null)" ]; then
  echo "$(date '+%F %T') ok=$ok failed=${failed[*]:-无} containers=${bad:-无} disk=${disk}% mem_avail=${mem}M" >> /opt/backups/health.log
  echo "$now" > "$STATE"
fi

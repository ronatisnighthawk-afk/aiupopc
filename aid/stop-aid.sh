#!/usr/bin/env bash
# 关停 AI 短剧工坊（2026-10-11 用户决定先不用）：可恢复。
#   1. 停止全部容器（数据在 /opt/aid/data，镜像保留）
#   2. 数据与密钥整体归档到 /opt/backups/aid-<日期>.tgz（MySQL 已停，数据目录可直接打包）
#   3. drama / drama-ops 两个地址改为跳转到 aiupopc.cn
#   4. Token 超市里短剧工坊专用的令牌停用（账号 aidrama 保留）
# 恢复：bash /opt/aid/deploy-aid.sh，再把 Caddyfile 里两个跳转改回 reverse_proxy aid-nginx:80 / :8090，并在 Token 超市启用令牌
set -euo pipefail
A=/opt/aid
E=/opt/edge/caddy
cd "$A"

echo "[1] 停止容器"
docker compose down 2>&1 | tail -3

echo "[2] 归档数据"
archive=/opt/backups/aid-$(date +%Y%m%d).tgz
mkdir -p /opt/backups && chmod 700 /opt/backups
tar -C / -czf "$archive" opt/aid/data opt/aid/secrets.env opt/aid/ACCESS.txt opt/aid/compose.yaml opt/aid/build
chmod 600 "$archive"
echo "  $archive $(du -sh "$archive" | cut -f1)"

echo "[3] 网关：两个地址跳转到首页"
backup="$E/Caddyfile.bak-$(date +%Y%m%d%H%M%S)"
cp -p "$E/Caddyfile" "$backup"
python3 - "$E/Caddyfile" <<'PY'
import re, sys
path = sys.argv[1]
text = open(path, encoding="utf-8").read()
for host, port in (("drama.aiupopc.cn", "80"), ("drama-ops.aiupopc.cn", "8090")):
    text = re.sub(r"(?ms)^%s \{\n.*?^\}" % re.escape(host),
                  "%s {\n\t# AI 短剧工坊已于 2026-10-11 关停，恢复时改回 reverse_proxy aid-nginx:%s\n\tredir https://aiupopc.cn 302\n}" % (host, port),
                  text)
text = text.replace("# AI 短剧工坊（AID Studio，/opt/aid）：用户端与后台管理端",
                    "# AI 短剧工坊（AID Studio，/opt/aid）：已关停，两个地址暂时跳转到首页")
with open(path, "r+", encoding="utf-8") as f:
    f.seek(0); f.write(text); f.truncate()
PY
if ! docker exec caddy-caddy-1 caddy validate --config /etc/caddy/Caddyfile --adapter caddyfile > /tmp/caddy-validate.log 2>&1; then
  cat "$backup" > "$E/Caddyfile"
  echo "  Caddy 配置校验失败，已还原" >&2
  tail -5 /tmp/caddy-validate.log >&2
  exit 1
fi
docker exec caddy-caddy-1 caddy reload --config /etc/caddy/Caddyfile --adapter caddyfile
for host in drama.aiupopc.cn drama-ops.aiupopc.cn; do
  echo "  https://$host -> $(curl -s -o /dev/null -w "%{http_code} %{redirect_url}" --max-time 8 "https://$host/")"
done

echo "[4] 停用 Token 超市里短剧工坊的令牌"
docker exec -i newapi-postgres-1 psql -U newapi -d new-api -At <<'SQL'
update tokens set status = 2 where user_id = (select id from users where username = 'aidrama') and deleted_at is null;
select 'aidrama 令牌状态：' || string_agg(name || '=' || status, ', ') from tokens where user_id = (select id from users where username = 'aidrama') and deleted_at is null;
SQL
free -m | sed -n 2p
echo "AID-STOPPED $(date +%T)"

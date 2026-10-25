#!/usr/bin/env bash
# 【历史脚本】10-10 域名切换用，写的是 10-25 三层拆分之前的目录（Token 超市、AIGC 当时在 /opt/aiupopc 下），不要整体重跑。
# AIupOPC 两个版本切到正式域名 aiupopc.cn（冀ICP备2026006567号-2）。可重复执行。
#   aiupopc.cn                         品牌首页（/opt/aiupopc-home）；www、aiupopc.com 跳转到这里
#   api.aiupopc.cn                     Token 超市，两个版本共用（/opt/aiupopc/newapi）
#   park / park-ops / park-studio      园区/政府版（/opt/aiupopc）
#   edu  / edu-ops  / edu-studio       校园版（/opt/aiupopc-campus）
# 旧的 *.duiyue.com.cn 地址跳转到对应的新地址。api.aiupopc.cn 还没解析时先用 park-api 顶上，解析生效后再跑一次即可。
# 之后需要重新部署两个门户、园区版 AIGC（域名和备案号是构建/启动时写进去的）。
set -euo pipefail
P=/opt/aiupopc
C=/opt/aiupopc-campus
H=/opt/aiupopc-home
E=/opt/edge/caddy
ICP='冀ICP备2026006567号-2'

# 先问域名的权威 DNS，再问几家公共 DNS：公共 DNS 可能缓存了加记录之前的「不存在」，任一个解析到就算生效
resolves() {
  local ns
  for ns in $(dig +short NS aiupopc.cn) 119.29.29.29 8.8.8.8 223.5.5.5; do
    dig +short +time=3 +tries=1 @"$ns" "$1" A 2>/dev/null | grep -qx 123.57.78.74 && return 0
  done
  return 1
}
if resolves api.aiupopc.cn; then API_READY=1; else API_READY=0; fi
echo "api.aiupopc.cn 解析：$([ $API_READY = 1 ] && echo 已生效 || echo 未生效，先用 park-api 顶上)"

echo "[1] 两个版本的 config.env"
[ -f "$P/config.env.bak-duiyue" ] || cp -p "$P/config.env" "$P/config.env.bak-duiyue"
cat > "$P/config.env" <<EOF
DOMAIN=aiupopc.cn
PORTAL_HOST=park.aiupopc.cn
ADMIN_HOST=park-ops.aiupopc.cn
# Token 超市两个版本共用
API_HOST=api.aiupopc.cn
AIGC_HOST=park-studio.aiupopc.cn
# 网站底部展示的备案号
ICP=$ICP
EOF
[ -f "$C/config.env.bak-duiyue" ] || cp -p "$C/config.env" "$C/config.env.bak-duiyue"
cat > "$C/config.env" <<EOF
DOMAIN=aiupopc.cn
PORTAL_HOST=edu.aiupopc.cn
ADMIN_HOST=edu-ops.aiupopc.cn
# Token 超市与园区/政府版共用（/opt/aiupopc/newapi）
API_HOST=api.aiupopc.cn
AIGC_HOST=edu-studio.aiupopc.cn
# 网站底部展示的备案号
ICP=$ICP
EOF
echo "  已更新"

echo "[2] 品牌首页"
mkdir -p "$H"
if [ -d /tmp/aiupopc-home ]; then
  cp -r /tmp/aiupopc-home/. "$H/"
  rm -rf /tmp/aiupopc-home
fi
(cd "$H" && docker compose up -d --quiet-pull 2>&1 | tail -2)
for _ in $(seq 1 15); do
  docker exec aiupopc-home-home-1 wget -q -O /dev/null http://127.0.0.1/ 2>/dev/null && break
  sleep 2
done
echo "  首页容器：$(docker ps --filter name=aiupopc-home-home-1 --format '{{.Status}}')"

echo "[3] Token 超市品牌（两个版本共用）"
options_sum() {
  docker exec -i newapi-postgres-1 psql -U newapi -d new-api -At     -c "select md5(string_agg(key || '=' || value, '|' order by key)) from options" < /dev/null
}
before=$(options_sum)
docker exec -i newapi-postgres-1 psql -U newapi -d new-api -v ON_ERROR_STOP=1 -q < "$P/newapi-brand.sql"
if [ "$(options_sum)" != "$before" ]; then
  # new-api 启动时才读配置；重启期间 Token 接口会中断几秒，所以只在配置真的变了时重启，并等它恢复
  docker restart newapi-new-api-1 > /dev/null
  for _ in $(seq 1 45); do
    [ "$(docker inspect -f '{{.State.Health.Status}}' newapi-new-api-1)" = healthy ] && break
    sleep 2
  done
  echo "  配置有变化，已重启 new-api（$(docker inspect -f '{{.State.Health.Status}}' newapi-new-api-1)）"
else
  echo "  配置没有变化，不重启 new-api"
fi

echo "[4] Caddy"
backup="$E/Caddyfile.bak-$(date +%Y%m%d%H%M%S)"
cp -p "$E/Caddyfile" "$backup"
python3 - "$E/Caddyfile" "$API_READY" <<'PY'
import re
import sys

path, api_ready = sys.argv[1], sys.argv[2] == "1"
text = open(path, encoding="utf-8").read()
api = "https://api.aiupopc.cn" if api_ready else "https://park-api.aiupopc.cn"


def redir(to, code):
    return "\tredir %s %d" % (to, code)


def proxy(upstream, gzip=True, guard=None):
    lines = ["\tencode zstd gzip"] if gzip else []
    if guard:
        lines.append("\timport /etc/caddy/guards/%s" % guard)
    lines.append("\treverse_proxy %s" % upstream)
    return "\n".join(lines)


# 旧地址 -> 新地址（临时跳转；API 用 307，保留请求方法和请求体）
OLD = {
    "aiup.duiyue.com.cn": redir("https://park.aiupopc.cn{uri}", 302),
    "aiup-ops.duiyue.com.cn": redir("https://park-ops.aiupopc.cn{uri}", 302),
    "aiup-api.duiyue.com.cn": redir(api + "{uri}", 307),
    "aiup-studio.duiyue.com.cn": redir("https://park-studio.aiupopc.cn{uri}", 302),
    "campus.duiyue.com.cn": redir("https://edu.aiupopc.cn{uri}", 302),
    "campus-admin.duiyue.com.cn": redir("https://edu-ops.aiupopc.cn{uri}", 302),
    "campus-api.duiyue.com.cn": redir(api + "{uri}", 307),
    "campus-aigc.duiyue.com.cn": redir("https://edu-studio.aiupopc.cn{uri}", 302),
}
NEW = [
    ("aiupopc.cn", proxy("aiupopc-home:80")),
    ("www.aiupopc.cn, aiupopc.com, www.aiupopc.com", redir("https://aiupopc.cn{uri}", 301)),
    ("park.aiupopc.cn", proxy("ruoyi-portal:80")),
    # 公共 AI 平台（/opt/aiupopc-platform）：前台与运营后台
    ("ai.aiupopc.cn", proxy("platform-portal:80")),
    ("ai-ops.aiupopc.cn", proxy("platform-admin:80")),
    ("park-ops.aiupopc.cn", proxy("ruoyi-admin:80")),
    ("park-studio.aiupopc.cn", proxy("aigc-studio:8800")),
    ("edu.aiupopc.cn", proxy("campus-portal:80")),
    ("edu-ops.aiupopc.cn", proxy("campus-admin:80")),
    # AIGC 创作平台两个版本共用一个（按访问地址区分版本）
    ("edu-studio.aiupopc.cn", proxy("aigc-studio:8800")),
    # 两个旧的 Token 子域名：api 生效前直接提供服务，生效后跳到 api
    ("park-api.aiupopc.cn, edu-api.aiupopc.cn",
     redir("https://api.aiupopc.cn{uri}", 307) if api_ready else proxy("newapi:3000", gzip=False)),
]
if api_ready:
    NEW.insert(2, ("api.aiupopc.cn", proxy("newapi:3000", gzip=False)))
want = dict(OLD)
want.update(NEW)

block_re = re.compile(r"^([^\s#{}][^{\n]*?)[ \t]*\{\n(.*?)^\}[ \t]*$", re.S | re.M)
seen = set()


def repl(m):
    addr = " ".join(m.group(1).split())
    if addr in want:
        seen.add(addr)
        return "%s {\n%s\n}" % (addr, want[addr])
    return m.group(0)


text = block_re.sub(repl, text)
text = text.replace(
    "# AIupOPC 社区（/opt/aiupopc）。演示期挂在 duiyue.com.cn 下，aiupopc 备案后换域名。",
    "# AIupOPC 园区/政府版的旧演示地址：2026-10-10 起跳转到 park.aiupopc.cn",
)
text = text.replace(
    "# AIupOPC 校园社区（/opt/aiupopc-campus）",
    "# AIupOPC 校园版的旧地址：2026-10-10 起跳转到 edu.aiupopc.cn",
)

missing = [(a, b) for a, b in NEW if a not in seen]
if missing:
    parts = []
    if "# AIupOPC 正式域名" not in text:
        parts.append(
            "# AIupOPC 正式域名（冀ICP备2026006567号）：aiupopc.cn 品牌首页（/opt/aiupopc-home），api 为两个版本共用的\n"
            "# Token 超市，park-* 为园区/政府版（/opt/aiupopc），edu-* 为校园版（/opt/aiupopc-campus）"
        )
    parts += ["%s {\n%s\n}" % (a, b) for a, b in missing]
    text = text.rstrip("\n") + "\n\n" + "\n\n".join(parts) + "\n"

# Caddyfile 是单文件挂载：原地覆盖写入，保持 inode 不变
with open(path, "r+", encoding="utf-8") as f:
    f.seek(0)
    f.write(text)
    f.truncate()
print("  更新已有站点 %d 个；新增：%s" % (len(seen), ", ".join(a for a, _ in missing) or "无"))
PY
if ! docker exec caddy-caddy-1 caddy validate --config /etc/caddy/Caddyfile --adapter caddyfile > /tmp/caddy-validate.log 2>&1; then
  cat "$backup" > "$E/Caddyfile"
  echo "  新配置校验失败，已还原：" >&2
  tail -5 /tmp/caddy-validate.log >&2
  exit 1
fi
docker exec caddy-caddy-1 caddy reload --config /etc/caddy/Caddyfile --adapter caddyfile
echo "  Caddy 已重载，等证书签发"
hosts="aiupopc.cn www.aiupopc.cn aiupopc.com www.aiupopc.com park.aiupopc.cn park-ops.aiupopc.cn park-studio.aiupopc.cn edu.aiupopc.cn edu-ops.aiupopc.cn edu-studio.aiupopc.cn park-api.aiupopc.cn edu-api.aiupopc.cn"
[ $API_READY = 1 ] && hosts="$hosts api.aiupopc.cn"
for host in $hosts; do
  code=000
  for _ in $(seq 1 20); do
    code=$(curl -s -o /dev/null -w "%{http_code}" --max-time 8 "https://$host/" || true)
    [ "$code" != 000 ] && break
    sleep 3
  done
  echo "  https://$host -> $code"
done
for host in aiup.duiyue.com.cn aiup-api.duiyue.com.cn campus.duiyue.com.cn campus-aigc.duiyue.com.cn; do
  echo "  https://$host -> $(curl -s -o /dev/null -w "%{http_code} %{redirect_url}" --max-time 8 "https://$host/x?y=1")"
done

echo "[5] 校园版原来那套 new-api（空的）停掉，数据卷保留"
(cd "$C/newapi" && docker compose stop > /dev/null 2>&1) || true

echo "[6] 校园版 ACCESS.txt"
(
  set -a
  . "$C/config.env"
  . "$C/secrets.env"
  set +a
  umask 077
  cat > "$C/ACCESS.txt" <<EOF
AIupOPC 校园版（123.57.78.74 · /opt/aiupopc-campus）
2026-10-10 起使用正式域名 aiupopc.cn（${ICP}）

门户：        https://${PORTAL_HOST}
运营后台：    https://${ADMIN_HOST}    admin / ${ADMIN_PASSWORD}
Token 超市：  https://${API_HOST}        与园区/政府版共用（管理员账号同园区版）
AIGC 创作台： https://${AIGC_HOST}     用校园社区账号登录（单点登录），不再需要单独口令

重新部署（可重复执行）：bash /opt/aiupopc-campus/deploy-campus.sh [campus-portal ...]
所有随机密码见 secrets.env。本文件不要外发。
EOF
)
echo "SWITCH-DONE $(date +%T)"

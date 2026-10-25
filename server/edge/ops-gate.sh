#!/usr/bin/env bash
# 后台门禁：四个后台（park-ops、edu-ops、ai-ops 运营后台，api.aiupopc.cn 的 Token 超市管理页面）在网关先过一道浏览器登录框
# （共用一个运维账号），过了才到各后台自己的登录页。Token 超市的 /v1 接口、/api 不受影响。
# 用法：bash /opt/edge/caddy/ops-gate.sh            第一次运行生成运维账号口令，并给四个站点块加上门禁（已有的不重复加）
#       bash /opt/edge/caddy/ops-gate.sh rotate     换一个新口令
# 口令只存在服务器 /opt/edge/caddy/guards/ops-gate.txt（600），查看：cat /opt/edge/caddy/guards/ops-gate.txt
# Caddyfile 是单文件挂载：原地写回，先备份，校验不过就还原。
set -euo pipefail
E=/opt/edge/caddy
G=$E/guards
mkdir -p "$G"

if [ ! -f "$G/ops-gate.txt" ] || [ "${1:-}" = rotate ]; then
  pw=$(openssl rand -base64 30 | tr -dc 'A-Za-z0-9' | head -c 20)
  hash=$(docker exec caddy-caddy-1 caddy hash-password --plaintext "$pw")
  ( umask 077
    printf 'user=ops\npassword=%s\n' "$pw" > "$G/ops-gate.txt"
    # 整站加门禁（运营后台）
    printf 'basic_auth {\n\tops %s\n}\n' "$hash" > "$G/ops-site.caddy"
    # 只拦管理页面（Token 超市：@community_token_html 是它的页面路由，接口不拦）
    printf 'basic_auth @community_token_html {\n\tops %s\n}\n' "$hash" > "$G/ops-api.caddy"
  )
  echo "已生成运维账号 ops 的口令（见 $G/ops-gate.txt）"
fi

changed=$(python3 - "$E/Caddyfile" <<'PY'
import re, shutil, sys, time
path = sys.argv[1]
SITE = "\timport /etc/caddy/guards/ops-site.caddy"
API = "        import /etc/caddy/guards/ops-api.caddy"
lines = open(path, encoding="utf-8").read().split("\n")
out, i = [], 0
while i < len(lines):
    line = lines[i]
    out.append(line)
    m = re.match(r"^(\S+) \{$", line)
    if m and m.group(1) in ("park-ops.aiupopc.cn", "edu-ops.aiupopc.cn", "ai-ops.aiupopc.cn"):
        if "guards/ops-site.caddy" not in lines[i + 1]:
            out.append(SITE)
    i += 1
text = "\n".join(out)
# Token 超市：门禁放在 route 里、跳转规则之后（公开页先跳走），在页面路由交给皮肤层之前
api_start = text.index("\napi.aiupopc.cn {\n")
api_end = text.index("\n}\n", api_start)
block = text[api_start:api_end]
if "guards/ops-api.caddy" not in block:
    anchor = "        handle @community_token_css {"
    assert block.count(anchor) == 1, "api.aiupopc.cn 站点块的结构和预期不一样"
    block = block.replace(anchor, API + "\n" + anchor)
    text = text[:api_start] + block + text[api_end:]
if text != open(path, encoding="utf-8").read():
    shutil.copy2(path, path + time.strftime(".bak-%Y%m%d%H%M%S"))
    with open(path, "r+", encoding="utf-8") as f:
        f.write(text)
        f.truncate()
    print("yes")
else:
    print("no")
PY
)
if ! docker exec caddy-caddy-1 caddy validate --config /etc/caddy/Caddyfile --adapter caddyfile > /dev/null 2>&1; then
  latest=$(ls -t "$E"/Caddyfile.bak-* | head -1)
  cat "$latest" > "$E/Caddyfile"
  echo "Caddyfile 校验失败，已用 $latest 还原" >&2
  exit 1
fi
if [ "$changed" = yes ] || [ "${1:-}" = rotate ]; then
  docker exec caddy-caddy-1 caddy reload --config /etc/caddy/Caddyfile --adapter caddyfile 2>&1 | grep -v "not formatted" || true
  echo "网关已重载：四个后台已加门禁"
else
  echo "门禁已存在，无需改动"
fi

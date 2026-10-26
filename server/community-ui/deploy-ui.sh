#!/usr/bin/env bash
# 部署模型聚合平台控制台的皮肤层（community-ui：nginx 反代 new-api 的页面，并用 sub_filter 注入 community.css）。
# 服务器目录 /opt/aiupopc-ui：compose.yaml + releases/<release>/（nginx.conf、public/）。每个 release 一个目录，旧的留着回退。
# 本地打包（仓库根目录）：tar -czf community-ui.tgz -C server community-ui → 传到服务器 /tmp/community-ui.tgz，然后：
#   bash /opt/aiupopc-ui/deploy-ui.sh community-20261026-2a-v3      切到这个 release
#   bash /opt/aiupopc-ui/deploy-ui.sh community-20261026-2a-v2      回退到上一个 release（v1 = community-20261021-01a15483-v1）
# 做的事：
#   1. 服务器上还没有这个 release 时从包里放进去（已有的不覆盖）；
#   2. token-home.html（模型聚合平台首页，由 newapi/deploy-token.sh brand 维护）沿用正在用的那份；
#   3. 先用同一个 nginx 镜像在 edge 网络里校验新配置，再把 compose.yaml 的挂载切到这个 release（先备份），重建容器；
#   4. 网关里 api.aiupopc.cn 的样式路由（@community_token_css）如果还写死某个 release 的路径，改成 /aiupopc-ui/*，
#      以后换 release 不用再改网关（Caddyfile 是单文件挂载：原地写回、先备份、校验不过就还原）。
set -euo pipefail
# 整个流程包在 main 里：第 1 步会用包里的新版本覆盖本脚本，bash 先读完整个函数再执行，覆盖不会读串
main() {
U=/opt/aiupopc-ui
E=/opt/edge/caddy
REL=${1:?用法：deploy-ui.sh <release 名>}
cd "$U"

log() { echo "$(date +%T) $*"; }

log "[1] release $REL"
if [ -f /tmp/community-ui.tgz ]; then
  rm -rf /tmp/community-ui-src
  mkdir -p /tmp/community-ui-src
  tar -xzf /tmp/community-ui.tgz -C /tmp/community-ui-src
  rm -f /tmp/community-ui.tgz
fi
if [ ! -d "$U/releases/$REL" ]; then
  [ -d "/tmp/community-ui-src/community-ui/releases/$REL" ] || { echo "  包里和服务器上都没有 release $REL" >&2; exit 1; }
  cp -a "/tmp/community-ui-src/community-ui/releases/$REL" "$U/releases/$REL"
  log "  已放到 $U/releases/$REL"
else
  log "  服务器上已有，不覆盖"
fi
[ -f /tmp/community-ui-src/community-ui/deploy-ui.sh ] && cp /tmp/community-ui-src/community-ui/deploy-ui.sh "$U/deploy-ui.sh"
chmod -R a+rX "$U/releases/$REL"

cur=$(docker inspect -f '{{range .Mounts}}{{if eq .Destination "/ui"}}{{.Source}}{{end}}{{end}}' aiupopc-community-ui 2>/dev/null || true)
if [ -n "$cur" ] && [ "$cur" != "$U/releases/$REL/public" ]; then
  for f in park/token-home.html campus/token-home.html; do
    if [ -f "$cur/$f" ]; then
      mkdir -p "$(dirname "$U/releases/$REL/public/$f")"
      cp -p "$cur/$f" "$U/releases/$REL/public/$f"
    fi
  done
  log "  首页 token-home.html 沿用 $cur 里正在用的"
fi

log "[2] 校验 nginx 配置"
image=$(python3 -c 'import json; print(json.load(open("/opt/aiupopc-ui/compose.yaml"))["services"]["community-ui"]["image"])')
docker run --rm --network edge \
  -v "$U/releases/$REL/public:/ui:ro" \
  -v "$U/releases/$REL/nginx.conf:/etc/nginx/conf.d/default.conf:ro" \
  "$image" nginx -t > /dev/null 2>&1 || { echo "  nginx 配置校验失败，没有切换" >&2; exit 1; }
log "  通过"

log "[3] 网关样式路由"
changed=$(python3 - "$E/Caddyfile" <<'PY'
import re, shutil, sys, time
path = sys.argv[1]
text = open(path, encoding="utf-8").read()
start = text.index("\napi.aiupopc.cn {\n")
end = text.index("\n}\n", start)
block = text[start:end]
new = re.sub(r"(@community_token_css \{\n\s+method GET HEAD\n\s+path) /aiupopc-ui/[^\s/]+/\*", r"\1 /aiupopc-ui/*", block)
if new != block:
    shutil.copy2(path, path + time.strftime(".bak-%Y%m%d%H%M%S"))
    text = text[:start] + new + text[end:]
    with open(path, "r+", encoding="utf-8") as f:
        f.write(text)
        f.truncate()
    print("yes")
else:
    print("no")
PY
)
if ! docker exec caddy-caddy-1 caddy validate --config /etc/caddy/Caddyfile --adapter caddyfile > /dev/null 2>&1; then
  if [ "$changed" = yes ]; then
    latest=$(ls -t "$E"/Caddyfile.bak-* | head -1)
    cat "$latest" > "$E/Caddyfile"
    echo "  Caddyfile 校验失败，已用 $latest 原地还原" >&2
  fi
  exit 1
fi
if [ "$changed" = yes ]; then
  docker exec caddy-caddy-1 caddy reload --config /etc/caddy/Caddyfile --adapter caddyfile 2>&1 | grep -v "not formatted" || true
  log "  已改成 /aiupopc-ui/* 并重载（原文件已备份为 Caddyfile.bak-*）"
else
  log "  无需改动"
fi

log "[4] 切换挂载并重建容器"
cp -p compose.yaml "compose.yaml.bak-$(date +%Y%m%d%H%M%S)"
python3 - compose.yaml "$REL" <<'PY'
import json, re, sys
path, rel = sys.argv[1:3]
data = json.load(open(path, encoding="utf-8"))
svc = data["services"]["community-ui"]
svc["volumes"] = [re.sub(r"/releases/[^/]+/", "/releases/%s/" % rel, v) for v in svc["volumes"]]
with open(path, "w", encoding="utf-8") as f:
    json.dump(data, f, indent=2, ensure_ascii=False)
    f.write("\n")
PY
# 容器当初以项目名 aiupopc-community-ui 创建（不是目录名），沿用它，否则会和同名容器冲突
docker compose -p aiupopc-community-ui up -d --force-recreate > /dev/null 2>&1
sleep 2
docker compose -p aiupopc-community-ui ps --format "table {{.Service}}\t{{.Status}}"
log "  挂载：$(docker inspect -f '{{range .Mounts}}{{.Source}} {{end}}' aiupopc-community-ui)"
echo "UI-DONE $(date +%T)"
}

main "$@"; exit $?

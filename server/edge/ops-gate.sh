#!/usr/bin/env bash
# 后台门禁：四个后台（park-ops、edu-ops、ai-ops 运营后台，api.aiupopc.cn 模型聚合平台的管理页面）在网关先过一道浏览器登录框
# （共用一个运维账号），过了才到各后台自己的登录页。模型聚合平台的 /v1 接口、/api 和用户页面不受影响。
# 模型聚合平台（2026-10-26 起对用户开放）：首页、价格页公开；用户控制台（令牌、钱包、在线体验、用量日志等）不过门禁，
# 只有管理页（渠道、用户、兑换码、系统设置、模型管理等，@community_token_admin_html）过门禁。本脚本负责在 api 站点块里
# 定义这个匹配器，去掉当初把首页和价格页跳走的规则（/register、/sign-up 仍跳到 AI 平台注册），
# 给 AI 平台一键进入用的 POST /api/oauth/state 补上跨域头（只认 https://ai.aiupopc.cn），
# 并且（2026-10-28 起）页面直接由 new-api 提供、不再经过 community-ui 换肤层。
# 2026-11-06 起的中文店面路由（@storefront_*，标记 aiupopc-storefront）由 platform/token/deploy-token.sh brand 插入，本脚本不增删它。可重复执行。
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
  )
  echo "已生成运维账号 ops 的口令（见 $G/ops-gate.txt）"
fi
# 模型聚合平台只拦管理页面（口令哈希与运营后台相同，从 ops-site.caddy 取）；接口和用户页面不拦
hash=$(awk '$1 == "ops" {print $2}' "$G/ops-site.caddy")
[ -n "$hash" ] || { echo "$G/ops-site.caddy 里没有口令哈希，先运行 rotate" >&2; exit 1; }
api_guard=$(printf 'basic_auth @community_token_admin_html {\n\tops %s\n}' "$hash")
api_guard_changed=no
if [ "$(cat "$G/ops-api.caddy" 2>/dev/null)" != "$api_guard" ]; then
  [ -f "$G/ops-api.caddy" ] && ( umask 077; cp -p "$G/ops-api.caddy" "$G/ops-api.caddy.prev" )
  ( umask 077; printf '%s\n' "$api_guard" > "$G/ops-api.caddy" )
  api_guard_changed=yes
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
# 模型聚合平台：门禁放在 route 里、注册跳转之后，在页面路由交给皮肤层之前
api_start = text.index("\napi.aiupopc.cn {\n")
api_end = text.index("\n}\n", api_start)
block = text[api_start:api_end]
if "guards/ops-api.caddy" not in block:
    # 门禁要放在交给页面的 handle 之前；换肤层停用后，第一个 handle 是兜底转给 new-api 的那个
    anchor = "        handle @community_token_css {" if "        handle @community_token_css {" in block else "        handle {\n"
    assert block.count(anchor) == 1, "api.aiupopc.cn 站点块的结构和预期不一样"
    block = block.replace(anchor, API + "\n" + anchor)
ADMIN = """    # 模型聚合平台的管理页（new-api 前端里只给管理员的路由）：网关门禁只罩这些；用户页（keys、wallet、playground、usage-logs 等）不罩
    @community_token_admin_html {
        method GET HEAD
        path_regexp community_token_admin_html ^/(?:channels|users|redemption-codes|subscriptions|system-settings|system-info|task-plugins|models|dashboard/(?:users|models|flow)|usage-logs/audit|console/(?:channel|user|redemption|setting|models|deployment|task|subscription))(?:/.*)?$
    }
"""
if "@community_token_admin_html {" not in block:
    i = block.index("    @community_token_html {")
    j = block.index("\n    }\n", i) + len("\n    }\n")
    block = block[:j] + ADMIN + block[j:]
# AI 平台的「进入模型聚合平台」在浏览器里跨域向 new-api 要登录 state：new-api 只给 /v1 加跨域头，/api 的实际响应没有，
# 这里只给 POST /api/oauth/state、来源是 AI 平台的请求补上（不带 cookie，不放宽其他接口）
CORS_MATCHER = """    @token_state_cors {
        path /api/oauth/state
        header Origin https://ai.aiupopc.cn
    }
"""
CORS_HEADER = """        header @token_state_cors {
            defer
            Access-Control-Allow-Origin https://ai.aiupopc.cn
            Vary Origin
        }
"""
if "@token_state_cors {" not in block:
    i = block.index("    @community_token_admin_html {")
    j = block.index("\n    }\n", i) + len("\n    }\n")
    block = block[:j] + CORS_MATCHER + block[j:]
if "header @token_state_cors" not in block:
    anchor = "        import /etc/caddy/guards/ops-api.caddy\n"
    assert block.count(anchor) == 1, "api.aiupopc.cn 站点块的结构和预期不一样"
    block = block.replace(anchor, CORS_HEADER + anchor)
# 2026-10-26 起首页、价格页对外开放：去掉当初跳到 AI 平台的两条规则（注册仍跳 AI 平台）
OLD_NOTE = """    # 对外只保留 AI 平台一个入口（2026-10-25）：Token 超市的公开页面跳到 ai.aiupopc.cn；
    # /v1 接口、/api、管理后台（/login、/console 等）不变。管理员请直接打开 https://api.aiupopc.cn/login
"""
NEW_NOTE = """    # AIupOPC 模型聚合平台（2026-10-26 起对用户开放）：首页、价格页公开，用户用 AIupOPC 账号一键登录（OIDC，AI 平台是登录方）；
    # 注册、充值在 AI 平台，所以 /register、/sign-up 跳到 AI 平台注册页。管理员仍从 https://api.aiupopc.cn/login 用密码登录
"""
if OLD_NOTE in block:
    block = block.replace(OLD_NOTE, NEW_NOTE)
for old in ("    @api_public_home {\n        method GET HEAD\n        path / /about\n    }\n",
            "    @api_public_pricing {\n        method GET HEAD\n        path /pricing /pricing/* /rankings\n    }\n",
            "        handle @api_public_home {\n            redir https://ai.aiupopc.cn/ 302\n        }\n",
            "        handle @api_public_pricing {\n            redir https://ai.aiupopc.cn/models 302\n        }\n"):
    block = block.replace(old, "")
assert "@api_public_home" not in block and "@api_public_pricing" not in block, "api.aiupopc.cn 站点块里的跳转规则和预期不一样"
# 2026-10-28 起用 new-api 原版界面：页面直接由 new-api 提供，不再经过 community-ui 换肤层（注入 community.css、HTML 白名单）。
# 下面两个匹配器定义留着，要恢复换肤时把这两个 handle 加回 route 里 import ops-api.caddy 之后即可
SKIN = ("        handle @community_token_css {\n            reverse_proxy aiupopc-community-ui:80\n        }\n",
        "        handle @community_token_html {\n            reverse_proxy aiupopc-community-ui:80\n        }\n")
for old in SKIN:
    block = block.replace(old, "")
SKIN_NOTE = "    # 换肤层（community-ui）已停用（2026-10-28 起用 new-api 原版界面），这两个匹配器留着备用，见 ops-gate.sh\n"
if SKIN_NOTE not in block:
    block = block.replace("    @community_token_css {\n", SKIN_NOTE + "    @community_token_css {\n", 1)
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
  # 只还原本次改过的：Caddyfile 用刚做的备份原地写回，门禁片段换回旧内容
  if [ "$changed" = yes ]; then
    latest=$(ls -t "$E"/Caddyfile.bak-* | head -1)
    cat "$latest" > "$E/Caddyfile"
    echo "Caddyfile 校验失败，已用 $latest 还原" >&2
  fi
  if [ "$api_guard_changed" = yes ] && [ -f "$G/ops-api.caddy.prev" ]; then
    cat "$G/ops-api.caddy.prev" > "$G/ops-api.caddy"
    echo "已还原 $G/ops-api.caddy" >&2
  fi
  exit 1
fi
rm -f "$G/ops-api.caddy.prev"
if [ "$changed" = yes ] || [ "$api_guard_changed" = yes ] || [ "${1:-}" = rotate ]; then
  docker exec caddy-caddy-1 caddy reload --config /etc/caddy/Caddyfile --adapter caddyfile 2>&1 | grep -v "not formatted" || true
  echo "网关已重载：三个运营后台整站门禁，模型聚合平台只罩管理页"
else
  echo "门禁已存在，无需改动"
fi

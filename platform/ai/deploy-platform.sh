#!/usr/bin/env bash
# 部署公共 AI 平台：前台 ai.aiupopc.cn + 运营后台 ai-ops.aiupopc.cn，独立的后端、数据库、账号与密钥（/opt/aiupopc-platform）。
# 园区版、校园版只在门户上区分：AI 办公的产品、咨询线索、推广渠道和兑换码，以及模型、智能体、算力目录和算力申请都由这里统一管理，
# 两版门户的目录浏览由门户 nginx 直接转到平台，需要登录的提交经平台内部接口调用；
# 同属平台层的 Token 超市在 /opt/aiupopc-platform/newapi（deploy-token.sh 部署，管理令牌也由它生成），AIGC 在 /opt/aiupopc-platform/aigc。
# 先部署平台，再部署园区版、校园版（两版的部署脚本要读这里生成的调用密钥）。
# 代码与园区版同源。本地在仓库根目录打包：
#   tar -czf platform-src.tgz --exclude=node_modules --exclude=target --exclude=dist --exclude=dist-platform --exclude=.git \
#     -C portal/park RuoYi-Vue-Plus plus-ui portal-web server.Dockerfile web.Dockerfile \
#     -C ../../platform/ai compose.yaml platform.Dockerfile portal-nginx.conf admin-nginx.conf platform-init.sql \
#       office-products-aliyun.sql model-descriptions.sql platform-capabilities.sql sync-model-meta.py platform-wallet.sql platform-notify.sql
# 传到服务器 /tmp/platform-src.tgz，本脚本和两个 e2e 测试放 /opt/aiupopc-platform/，然后：
#   bash /opt/aiupopc-platform/deploy-platform.sh [要构建的服务...]
#   不带参数构建全部（platform-server platform-admin platform-portal）；例如只改了前台：deploy-platform.sh platform-portal
# 可重复执行：数据库只在数据卷为空时初始化；AI 办公结构补丁、钱包与券补（表结构、菜单、默认关闭的券种）、消息通知、模型简介每次都执行（幂等）。
# 阿里云短信是三个站点共用的公共服务：SMS_ACCESS_KEY_ID / SMS_ACCESS_KEY_SECRET / SMS_SIGNATURE / SMS_TEMPLATE_ID 填在本目录的
# secrets.env 里，园区版、校园版的部署脚本也从这里读；没填时三个站点都走测试模式（验证码不发短信，直接返回给页面）。
# 审核结果的通知短信只由平台发：SMS_NOTICE_APPROVED_TEMPLATE / SMS_NOTICE_REJECTED_TEMPLATE（阿里云通知模板号）也写在 secrets.env，
# 没写的那一类只记发送记录（空跑），不发。
set -euo pipefail
P=/opt/aiupopc-platform
R=$P/ruoyi
G=/opt/edge/caddy
mkdir -p "$R/init"
chmod 700 "$P"
cd "$P"

log() { echo "$(date +%T) $*"; }

log "[0] 配置与密钥（缺的才生成，只追加不覆盖）"
if [ ! -f config.env ]; then
  icp=$(grep '^ICP=' /opt/aiupopc/config.env | cut -d= -f2- || true)
  cat > config.env <<EOF
# AIupOPC AI 平台
PORTAL_HOST=ai.aiupopc.cn
ADMIN_HOST=ai-ops.aiupopc.cn
# Token 超市（园区版、校园版也在用）
API_HOST=api.aiupopc.cn
# AIGC 创作台里 AI 平台用户的入口（用 AI 平台账号单点登录）
AIGC_HOST=ai-studio.aiupopc.cn
# 网站底部展示的备案号
ICP=${icp}
EOF
  log "  已生成 config.env"
fi
# 后来加的配置项：旧的 config.env 里没有就补上
grep -q '^AIGC_HOST=' config.env || echo 'AIGC_HOST=ai-studio.aiupopc.cn' >> config.env
touch secrets.env
chmod 600 secrets.env
rand_hex() { openssl rand -hex "$1"; }
rand_alnum() { openssl rand -base64 48 | tr -dc 'A-Za-z0-9' | head -c "$1"; }
add_secret() { # 名称 值
  if ! grep -q "^$1=" secrets.env; then
    echo "$1=$2" >> secrets.env
    log "  已生成 $1"
  fi
}
add_secret ADMIN_PASSWORD "$(rand_alnum 16)"
add_secret MYSQL_ROOT_PASSWORD "$(rand_hex 16)"
add_secret REDIS_PASSWORD "$(rand_hex 16)"
add_secret JWT_SECRET "$(rand_hex 32)"
add_secret SSO_SECRET "$(rand_hex 32)"
# 用来加密已开通的 Token 平台账号，生成后不要再改，否则已开通的账号要全部重开
add_secret NEWAPI_ACCOUNT_SECRET "$(rand_hex 32)"
# 园区版、校园版后端调用平台内部接口（AI 办公咨询、兑换码）的密钥；两版的部署脚本从这里读取
add_secret PLATFORM_PARK_SECRET "$(rand_hex 32)"
add_secret PLATFORM_EDU_SECRET "$(rand_hex 32)"
# 模型聚合平台（new-api）一键登录：平台是 OIDC 登录方，new-api 换令牌时用这个客户端密钥（写进 new-api 的 oidc.client_secret）
add_secret NEWAPI_OIDC_CLIENT_SECRET "$(rand_hex 32)"
if ! grep -q '^API_REQUEST_PUBLIC_KEY=' secrets.env; then
  # 接口加密用的两对 RSA 密钥：请求（前端公钥加密、后端私钥解密）与响应（后端公钥加密、前端私钥解密）
  tmp=$(mktemp -d)
  openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$tmp/req.pem" 2>/dev/null
  openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$tmp/resp.pem" 2>/dev/null
  {
    echo "API_REQUEST_PUBLIC_KEY=$(openssl pkey -in "$tmp/req.pem" -pubout 2>/dev/null | grep -v -- '-----' | tr -d '\n')"
    echo "API_REQUEST_PRIVATE_KEY=$(grep -v -- '-----' "$tmp/req.pem" | tr -d '\n')"
    echo "API_RESPONSE_PUBLIC_KEY=$(openssl pkey -in "$tmp/resp.pem" -pubout 2>/dev/null | grep -v -- '-----' | tr -d '\n')"
    echo "API_RESPONSE_PRIVATE_KEY=$(grep -v -- '-----' "$tmp/resp.pem" | tr -d '\n')"
  } >> secrets.env
  rm -rf "$tmp"
  log "  已生成接口加密 RSA 密钥对"
fi
set -a
. ./config.env
. ./secrets.env
NEWAPI_ADMIN_TOKEN=${NEWAPI_ADMIN_TOKEN:-}
NEWAPI_POSTGRES_PASSWORD=${NEWAPI_POSTGRES_PASSWORD:-}
SMS_ACCESS_KEY_ID=${SMS_ACCESS_KEY_ID:-}
SMS_ACCESS_KEY_SECRET=${SMS_ACCESS_KEY_SECRET:-}
SMS_SIGNATURE=${SMS_SIGNATURE:-}
SMS_TEMPLATE_ID=${SMS_TEMPLATE_ID:-}
SMS_NOTICE_APPROVED_TEMPLATE=${SMS_NOTICE_APPROVED_TEMPLATE:-}
SMS_NOTICE_REJECTED_TEMPLATE=${SMS_NOTICE_REJECTED_TEMPLATE:-}
PORTAL_SMS_MOCK=true
[ -n "$SMS_ACCESS_KEY_ID" ] && PORTAL_SMS_MOCK=false
set +a
[ -n "$NEWAPI_ADMIN_TOKEN" ] || { echo "  secrets.env 里没有 NEWAPI_ADMIN_TOKEN，先部署 Token 超市（newapi/deploy-token.sh）" >&2; exit 1; }
[ -n "$NEWAPI_POSTGRES_PASSWORD" ] || { echo "  secrets.env 里没有 NEWAPI_POSTGRES_PASSWORD，先部署 Token 超市（newapi/deploy-token.sh）" >&2; exit 1; }
docker network inspect newapi_default > /dev/null 2>&1 || { echo "  没有 Token 超市的 newapi_default 网络，先部署 Token 超市" >&2; exit 1; }
log "  短信：$([ "$PORTAL_SMS_MOCK" = true ] && echo 测试模式（未配置阿里云短信） || echo "阿里云短信 ${SMS_SIGNATURE}")"
log "  通知短信：$([ "$PORTAL_SMS_MOCK" = false ] && [ -n "$SMS_NOTICE_APPROVED_TEMPLATE" ] && [ -n "$SMS_NOTICE_REJECTED_TEMPLATE" ] && echo "真实发送（通过 ${SMS_NOTICE_APPROVED_TEMPLATE}，未通过 ${SMS_NOTICE_REJECTED_TEMPLATE}）" || echo 空跑（只记发送记录，模板号或短信服务没配齐）)"

log "[1] 代码"
if [ -f /tmp/platform-src.tgz ]; then
  rm -rf "$R/RuoYi-Vue-Plus" "$R/plus-ui" "$R/portal-web"
  tar -xzf /tmp/platform-src.tgz -C "$R"
  rm -f /tmp/platform-src.tgz
  # 只在首次初始化数据库时用到
  mv -f "$R/office-products-aliyun.sql" "$R/init/5-office-products.sql"
  mv -f "$R/platform-init.sql" "$R/init/6-platform.sql"
  log "  已解包新代码"
fi
[ -d "$R/RuoYi-Vue-Plus" ] || { echo "  没有代码：先把 platform-src.tgz 传到 /tmp" >&2; exit 1; }

log "[2] 编排变量与前端构建参数（密钥只写在服务器上）"
(
  umask 077
  cat > "$R/.env" <<EOF
MYSQL_ROOT_PASSWORD=${MYSQL_ROOT_PASSWORD}
REDIS_PASSWORD=${REDIS_PASSWORD}
JWT_SECRET=${JWT_SECRET}
API_REQUEST_PRIVATE_KEY=${API_REQUEST_PRIVATE_KEY}
API_RESPONSE_PUBLIC_KEY=${API_RESPONSE_PUBLIC_KEY}
NEWAPI_ADMIN_TOKEN=${NEWAPI_ADMIN_TOKEN}
NEWAPI_ACCOUNT_SECRET=${NEWAPI_ACCOUNT_SECRET}
SSO_SECRET=${SSO_SECRET}
PLATFORM_PARK_SECRET=${PLATFORM_PARK_SECRET}
PLATFORM_EDU_SECRET=${PLATFORM_EDU_SECRET}
NEWAPI_POSTGRES_PASSWORD=${NEWAPI_POSTGRES_PASSWORD}
NEWAPI_OIDC_CLIENT_SECRET=${NEWAPI_OIDC_CLIENT_SECRET}
API_HOST=${API_HOST}
AIGC_HOST=${AIGC_HOST}
SMS_ACCESS_KEY_ID=${SMS_ACCESS_KEY_ID}
SMS_ACCESS_KEY_SECRET=${SMS_ACCESS_KEY_SECRET}
SMS_SIGNATURE=${SMS_SIGNATURE}
SMS_TEMPLATE_ID=${SMS_TEMPLATE_ID}
SMS_NOTICE_APPROVED_TEMPLATE=${SMS_NOTICE_APPROVED_TEMPLATE}
SMS_NOTICE_REJECTED_TEMPLATE=${SMS_NOTICE_REJECTED_TEMPLATE}
PORTAL_SMS_MOCK=${PORTAL_SMS_MOCK}
EOF
  # 申请中心里入驻申请、学生认证「去门户后台」的地址（两版门户的运营后台）
  park_admin=$(grep '^ADMIN_HOST=' /opt/aiupopc/config.env 2>/dev/null | cut -d= -f2- || true)
  edu_admin=$(grep '^ADMIN_HOST=' /opt/aiupopc-campus/config.env 2>/dev/null | cut -d= -f2- || true)
  cat > "$R/plus-ui/.env.production.local" <<EOF
VITE_APP_TITLE = AIupOPC AI 平台运营后台
VITE_APP_EDITION = platform
VITE_APP_LOGO_TITLE = AI 平台运营
VITE_APP_PARK_ADMIN_URL = 'https://${park_admin:-park-ops.aiupopc.cn}'
VITE_APP_EDU_ADMIN_URL = 'https://${edu_admin:-edu-ops.aiupopc.cn}'
VITE_APP_RSA_PUBLIC_KEY = '${API_REQUEST_PUBLIC_KEY}'
VITE_APP_RSA_PRIVATE_KEY = '${API_RESPONSE_PRIVATE_KEY}'
EOF
  cat > "$R/portal-web/.env.production.local" <<EOF
VITE_APP_RSA_PUBLIC_KEY = '${API_REQUEST_PUBLIC_KEY}'
VITE_APP_API_BASE_URL = 'https://${API_HOST}/v1'
VITE_APP_STUDIO_URL = 'https://${AIGC_HOST}'
VITE_APP_ICP = '${ICP:-}'
EOF
)

log "[3] 管理员初始密码（只在首次初始化数据库时生效；账号 admin，密码见 secrets.env 的 ADMIN_PASSWORD）"
hash=$(ADMIN_PASSWORD="$ADMIN_PASSWORD" python3 -W ignore -c 'import crypt, os; print(crypt.crypt(os.environ["ADMIN_PASSWORD"], crypt.mksalt(crypt.METHOD_BLOWFISH)))')
printf "update sys_user set password = '%s' where user_name = 'admin';\nupdate sys_user set status = '1' where user_name in ('test', 'test1');\n" "$hash" > "$R/init/7-security.sql"
# 容器里的 mysql 用户要读得到（内容是哈希，上层目录 700 已挡住其他用户）
chmod 644 "$R/init/"*.sql

cd "$R"
log "[4] 构建镜像（逐个构建，避免同时占用太多内存）"
targets=("$@")
[ ${#targets[@]} -eq 0 ] && targets=(platform-server platform-admin platform-portal)
for t in "${targets[@]}"; do
  log "  构建 $t"
  docker compose build "$t"
done

wait_healthy() { # 服务名
  local cid
  cid=$(docker compose ps -q "$1")
  for _ in $(seq 1 120); do
    [ "$(docker inspect -f '{{.State.Health.Status}}' "$cid" 2>/dev/null)" = healthy ] && return 0
    sleep 2
  done
  echo "  $1 没有变成 healthy" >&2
  return 1
}
db() { docker compose exec -T platform-mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot -N --default-character-set=utf8mb4 ry-vue'; }

log "[5] 数据库（首次启动会导入表结构、产品目录与平台菜单，约 1 分钟）"
docker compose up -d platform-mysql platform-redis
wait_healthy platform-mysql
wait_healthy platform-redis
# 与园区版、校园版共用的结构补丁（AI 办公与兑换码、算力申请来源），可重复执行
db < RuoYi-Vue-Plus/script/sql/portal-office.sql
db < RuoYi-Vue-Plus/script/sql/portal-capabilities.sql
# 运营后台显示三站共用的智能体广场、算力超市、算力申请（平台库首次初始化时隐藏过）
db < platform-capabilities.sql
# 钱包与券补（2A）：券、规则、批次、流水、记账水位、申请摘要、门户成员的表结构（三库一致），以及平台的菜单、字典与默认关闭的券种
db < RuoYi-Vue-Plus/script/sql/portal-wallet.sql
db < platform-wallet.sql
# 消息通知（2B）：站内消息、通知短信发送记录的表结构（三库一致），以及平台运营后台「消息通知」菜单
db < RuoYi-Vue-Plus/script/sql/portal-notify.sql
db < platform-notify.sql
log "  结构与菜单补丁已执行"

log "[6] 启动"
docker compose up -d
for _ in $(seq 1 60); do
  # 不用 grep -q：日志很大时 grep 提前退出会让 docker compose logs 收到 SIGPIPE，在 pipefail 下被判为失败
  if docker compose logs platform-server 2>/dev/null | grep "Started DromaraApplication" > /dev/null; then
    log "  后端已启动"
    break
  fi
  sleep 5
done
# 模型聚合平台的「用 AIupOPC 账号登录」：把 OIDC 配置写进 new-api（管理员令牌调 /api/option/，可重复执行）。
# 授权页在平台前台；换令牌、查用户信息由 new-api 在内网直连 platform-server。密钥经环境变量传给脚本，不打印
log "  模型聚合平台一键登录（OIDC）配置"
API_HOST="$API_HOST" PORTAL_HOST="$PORTAL_HOST" NEWAPI_ADMIN_TOKEN="$NEWAPI_ADMIN_TOKEN" NEWAPI_OIDC_CLIENT_SECRET="$NEWAPI_OIDC_CLIENT_SECRET" python3 - <<'PY'
import json, os, urllib.request
api, portal = os.environ["API_HOST"], os.environ["PORTAL_HOST"]
options = [
    ("oidc.client_id", "token-market"),
    ("oidc.client_secret", os.environ["NEWAPI_OIDC_CLIENT_SECRET"]),
    ("oidc.display_name", "AIupOPC 账号"),
    ("oidc.authorization_endpoint", "https://%s/oauth/authorize" % portal),
    ("oidc.token_endpoint", "http://platform-server:8080/portal/oidc/token"),
    ("oidc.user_info_endpoint", "http://platform-server:8080/portal/oidc/userinfo"),
    ("oidc.enabled", "true"),
    # 控制台钱包页的「需要兑换码？点此获取」指向 AI 平台「我的 → 钱包与券」（兑换码只在 AI 平台用，2026-10-26 起）
    ("TopUpLink", "https://%s/user?tab=wallet" % portal),
]
for key, value in options:
    req = urllib.request.Request("https://%s/api/option/" % api, method="PUT",
                                 data=json.dumps({"key": key, "value": value}).encode(),
                                 headers={"Authorization": "Bearer " + os.environ["NEWAPI_ADMIN_TOKEN"], "New-Api-User": "1",
                                          "Content-Type": "application/json", "User-Agent": "deploy-platform"})
    with urllib.request.urlopen(req, timeout=30) as resp:
        body = json.loads(resp.read().decode())
    if not body.get("success"):
        raise SystemExit("    写入 %s 失败：%s" % (key, body.get("message")))
print("    已写入 %d 项（显示名「AIupOPC 账号」，授权页 https://%s/oauth/authorize；充值链接指向钱包与券）" % (len(options), portal))
PY
# 后端启动时会从 Token 超市同步模型，同步完再补模型简介（只填空着的）
for _ in $(seq 1 24); do
  [ "$(echo 'select count(*) from portal_model' | db)" -gt 0 ] && break
  sleep 5
done
db < model-descriptions.sql
log "  模型 $(echo "select count(*) from portal_model where status = '0'" | db) 个上架，简介已补齐"
# 同一份简介同步到模型聚合平台的模型广场（只补空着的，不覆盖在 new-api 后台改过的）
python3 "$R/sync-model-meta.py" || log "  模型聚合平台的模型简介同步失败（不影响平台），可稍后手动执行 python3 $R/sync-model-meta.py"

log "[7] 网关（只改平台的两个站点块，原地写回：Caddyfile 是单文件挂载，换文件会让容器看不到新内容）"
changed=$(python3 - "$G/Caddyfile" "$PORTAL_HOST" "$ADMIN_HOST" <<'PY'
import os, re, shutil, sys, time
path, portal, admin = sys.argv[1:4]
blocks = {
    portal: ("AIupOPC AI 平台前台（/opt/aiupopc-platform，独立的后端与数据库）", "platform-portal:80"),
    admin: ("AIupOPC AI 平台运营后台", "platform-admin:80"),
}
# 运营后台的门禁（/opt/edge/caddy/ops-gate.sh 生成）：改写站点块时保留
GUARD = ["\timport /etc/caddy/guards/ops-site.caddy"] if os.path.exists(os.path.dirname(path) + "/guards/ops-site.caddy") else []
def body(host, upstream):
    return (GUARD if host == admin else []) + ["\tencode zstd gzip", "\treverse_proxy " + upstream]
lines = open(path, encoding="utf-8").read().split("\n")
out, i, done = [], 0, set()
while i < len(lines):
    m = re.match(r"^(\S+) \{$", lines[i])
    if m and m.group(1) in blocks:
        host = m.group(1)
        while out and out[-1].startswith("#"):  # 站点块上方的旧说明一起换掉
            out.pop()
        j = i
        while lines[j] != "}":
            j += 1
        comment, upstream = blocks[host]
        out += ["# " + comment, host + " {"] + body(host, upstream) + ["}"]
        done.add(host)
        i = j + 1
        continue
    out.append(lines[i])
    i += 1
for host in (portal, admin):
    if host not in done:
        comment, upstream = blocks[host]
        while out and out[-1] == "":
            out.pop()
        out += ["", "# " + comment, host + " {"] + body(host, upstream) + ["}", ""]
new = "\n".join(out)
old = open(path, encoding="utf-8").read()
if new != old:
    shutil.copy2(path, path + time.strftime(".bak-%Y%m%d%H%M%S"))
    with open(path, "r+", encoding="utf-8") as f:
        f.write(new)
        f.truncate()
    print("yes")
else:
    print("no")
PY
)
if ! docker exec caddy-caddy-1 caddy validate --config /etc/caddy/Caddyfile --adapter caddyfile > /dev/null 2>&1; then
  echo "  Caddyfile 校验失败，请用最新的 Caddyfile.bak-* 恢复（原地写回）后排查" >&2
  exit 1
fi
if [ "$changed" = yes ]; then
  docker exec caddy-caddy-1 caddy reload --config /etc/caddy/Caddyfile --adapter caddyfile
  log "  网关已更新并重载（原文件已备份为 Caddyfile.bak-*）"
else
  log "  网关无需改动"
fi

docker compose ps --format "table {{.Service}}\t{{.Status}}"
echo "PLATFORM-DONE $(date +%T)"

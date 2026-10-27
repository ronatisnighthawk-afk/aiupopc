#!/usr/bin/env bash
# 在服务器上部署 AIupOPC 的 RuoYi 部分：解包代码、生成配置、构建镜像、启动。
# 用法：bash /opt/aiupopc/ruoyi/deploy-ruoyi.sh [build-only-service...]
# 可重复执行；数据库只在数据卷为空时初始化。
set -euo pipefail
B=/opt/aiupopc
R=$B/ruoyi
cd "$R"

echo "[0] 随机密钥（缺的才生成，只追加不覆盖）"
# 只管门户自己的密钥：SSO_SECRET 签发 AIGC 单点登录票据；NEWAPI_ACCOUNT_SECRET 加密本门户开通的 Token 账号，
# 生成后不要再改，否则已开通的账号要全部重开。Token 超市、AIGC 的密钥归各自的层管（见 README）
for name in SSO_SECRET NEWAPI_ACCOUNT_SECRET; do
  if ! grep -q "^${name}=" "$B/secrets.env"; then
    echo "${name}=$(openssl rand -hex 32)" >> "$B/secrets.env"
    echo "  已生成 ${name}"
  fi
done

set -a
. "$B/config.env"
. "$B/secrets.env"
# 平台层（/opt/aiupopc-platform）给门户的调用密钥：Token 超市管理令牌（开户、充值）、公共 AI 平台内部接口密钥
# （AI 办公咨询与兑换码），以及三个站点共用的阿里云短信
platform_get() { grep "^$1=" /opt/aiupopc-platform/secrets.env 2>/dev/null | cut -d= -f2- || true; }
NEWAPI_ADMIN_TOKEN=$(platform_get NEWAPI_ADMIN_TOKEN)
PLATFORM_CLIENT_SECRET=$(platform_get PLATFORM_PARK_SECRET)
SMS_ACCESS_KEY_ID=$(platform_get SMS_ACCESS_KEY_ID)
SMS_ACCESS_KEY_SECRET=$(platform_get SMS_ACCESS_KEY_SECRET)
SMS_SIGNATURE=$(platform_get SMS_SIGNATURE)
SMS_TEMPLATE_ID=$(platform_get SMS_TEMPLATE_ID)
# 统一认证：账号中心是公共 AI 平台（登录、注册、找回密码都跳到平台）；config.env 里写 AUTH_MODE=local 可关掉，
# 改用本门户自己的账号（私有化部署时用）
if [ "${AUTH_MODE:-central}" = local ]; then
  PORTAL_AUTH_CENTRAL_URL=
else
  PORTAL_AUTH_CENTRAL_URL="https://$(grep '^PORTAL_HOST=' /opt/aiupopc-platform/config.env | cut -d= -f2-)"
fi
set +a
echo "  统一认证：${PORTAL_AUTH_CENTRAL_URL:-关闭（本门户账号）}"
[ -n "$NEWAPI_ADMIN_TOKEN" ] || { echo "  /opt/aiupopc-platform/secrets.env 里没有 NEWAPI_ADMIN_TOKEN，先部署 Token 超市" >&2; exit 1; }
[ -n "$PLATFORM_CLIENT_SECRET" ] || { echo "  /opt/aiupopc-platform/secrets.env 里没有 PLATFORM_PARK_SECRET，先部署公共 AI 平台（deploy-platform.sh）" >&2; exit 1; }

echo "[1] 代码"
if [ -f /tmp/aiupopc-src.tgz ]; then
  rm -rf RuoYi-Vue-Plus plus-ui portal-web
  tar -xzf /tmp/aiupopc-src.tgz -C "$R"
  rm -f /tmp/aiupopc-src.tgz
  echo "  已解包新代码"
fi
if [ -f /tmp/aiupopc-compose.yaml ]; then
  mv /tmp/aiupopc-compose.yaml compose.yaml
  echo "  compose.yaml 已更新"
fi

echo "[2] 后端 .env 与前端构建参数"
# 短信服务（阿里云）：密钥填在 /opt/aiupopc-platform/secrets.env 里（三个站点共用）；
# 没填时门户走测试模式（验证码不发短信，直接返回给页面）
PORTAL_SMS_MOCK=true
[ -n "${SMS_ACCESS_KEY_ID:-}" ] && PORTAL_SMS_MOCK=false
echo "  短信：$([ "$PORTAL_SMS_MOCK" = true ] && echo 测试模式（未配置阿里云短信） || echo 阿里云短信 ${SMS_SIGNATURE:-})"
(
  umask 077
  cat > .env <<EOF
MYSQL_ROOT_PASSWORD=${MYSQL_ROOT_PASSWORD}
REDIS_PASSWORD=${RUOYI_REDIS_PASSWORD}
JWT_SECRET=${JWT_SECRET}
API_REQUEST_PRIVATE_KEY=${API_REQUEST_PRIVATE_KEY}
API_RESPONSE_PUBLIC_KEY=${API_RESPONSE_PUBLIC_KEY}
NEWAPI_ADMIN_TOKEN=${NEWAPI_ADMIN_TOKEN}
NEWAPI_ACCOUNT_SECRET=${NEWAPI_ACCOUNT_SECRET}
SSO_SECRET=${SSO_SECRET}
PLATFORM_CLIENT_SECRET=${PLATFORM_CLIENT_SECRET}
PORTAL_AUTH_CENTRAL_URL=${PORTAL_AUTH_CENTRAL_URL}
SMS_ACCESS_KEY_ID=${SMS_ACCESS_KEY_ID:-}
SMS_ACCESS_KEY_SECRET=${SMS_ACCESS_KEY_SECRET:-}
SMS_SIGNATURE=${SMS_SIGNATURE:-}
SMS_TEMPLATE_ID=${SMS_TEMPLATE_ID:-}
PORTAL_SMS_MOCK=${PORTAL_SMS_MOCK}
EOF
  cat > plus-ui/.env.production.local <<EOF
VITE_APP_RSA_PUBLIC_KEY = '${API_REQUEST_PUBLIC_KEY}'
VITE_APP_RSA_PRIVATE_KEY = '${API_RESPONSE_PRIVATE_KEY}'
EOF
  cat > portal-web/.env.production.local <<EOF
VITE_APP_RSA_PUBLIC_KEY = '${API_REQUEST_PUBLIC_KEY}'
VITE_APP_API_BASE_URL = 'https://${API_HOST}/v1'
VITE_APP_STUDIO_URL = 'https://${AIGC_HOST}'
VITE_APP_AUTH_CENTRAL_URL = '${PORTAL_AUTH_CENTRAL_URL}'
VITE_APP_AUTH_CLIENT = 'park'
VITE_APP_ICP = '${ICP:-}'
VITE_APP_DEMO_NOTICE = '演示环境：页面中的企业、需求、案例等均为示例数据'
EOF
)
echo "  已生成（密钥只写在服务器上）"

echo "[3] 管理员初始密码（只在首次初始化数据库时生效）"
mkdir -p init
hash=$(ADMIN_PASSWORD="$ADMIN_PASSWORD" python3 -W ignore -c 'import crypt, os; print(crypt.crypt(os.environ["ADMIN_PASSWORD"], crypt.mksalt(crypt.METHOD_BLOWFISH)))')
printf "update sys_user set password = '%s' where user_name = 'admin';\nupdate sys_user set status = '1' where user_name in ('test', 'test1');\n" "$hash" > init/4-security.sql
# 容器里的 mysql 用户要读得到（内容是哈希，上层目录 700 已挡住其他用户）
chmod 644 init/4-security.sql

echo "[4] 构建镜像 $(date +%T)"
docker compose build "$@"
echo "  构建完成 $(date +%T)"

echo "[5] 启动"
docker compose up -d
echo "  已启动 $(date +%T)"
echo "[5b] 门户结构补丁（可重复执行）：AI 办公、算力申请表结构；本版后台的 AI 办公、模型 / 智能体 / 算力菜单隐藏（统一在公共 AI 平台管理）；钱包与券补、申请摘要同步、AIGC 作品进展厅、消息通知的表结构"
for i in $(seq 1 30); do
  docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqladmin -uroot ping' > /dev/null 2>&1 && break
  sleep 2
done
for patch in portal-office.sql portal-office-remote.sql portal-capabilities.sql portal-capabilities-remote.sql portal-auth.sql portal-wallet.sql portal-notify.sql; do
  docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot --default-character-set=utf8mb4 ry-vue' \
    < "RuoYi-Vue-Plus/script/sql/$patch"
  echo "  已执行 $patch"
done

echo "[6] 等后端就绪"
for i in $(seq 1 60); do
  # 不用 grep -q：日志很大时 grep 提前退出会让 docker compose logs 收到 SIGPIPE，在 pipefail 下被判为失败
  if docker compose logs server 2>/dev/null | grep "Started DromaraApplication" > /dev/null; then
    echo "  后端已启动（约 $((i * 10)) 秒）"
    break
  fi
  sleep 10
done
docker compose ps --format "table {{.Service}}\t{{.Status}}"
echo "DEPLOY-DONE $(date +%T)"

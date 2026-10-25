#!/usr/bin/env bash
# AIupOPC 社区：在 /opt/aiupopc 生成配置和全新密钥，并启动 new-api。
# 密钥只写在服务器上，不打印。可重复执行：已有的 secrets.env 不会被覆盖。
set -euo pipefail
B=/opt/aiupopc
mkdir -p "$B"/{newapi,aigc,ruoyi}
chmod 700 "$B"
cd "$B"

rand_hex() { openssl rand -hex "$1"; }
rand_alnum() { openssl rand -base64 48 | tr -dc 'A-Za-z0-9' | head -c "$1"; }

echo "[1] config.env（演示期先用 duiyue.com.cn 的子域名，aiupopc 备案下来后改这里）"
cat > config.env <<EOF
DOMAIN=duiyue.com.cn
PORTAL_HOST=aiup.duiyue.com.cn
ADMIN_HOST=aiup-ops.duiyue.com.cn
API_HOST=aiup-api.duiyue.com.cn
AIGC_HOST=aiup-studio.duiyue.com.cn
EOF

echo "[2] secrets.env"
if [ ! -f secrets.env ]; then
  tmp=$(mktemp -d)
  openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$tmp/req.pem" 2>/dev/null
  openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$tmp/resp.pem" 2>/dev/null
  req_priv=$(grep -v -- '-----' "$tmp/req.pem" | tr -d '\n')
  req_pub=$(openssl pkey -in "$tmp/req.pem" -pubout 2>/dev/null | grep -v -- '-----' | tr -d '\n')
  resp_priv=$(grep -v -- '-----' "$tmp/resp.pem" | tr -d '\n')
  resp_pub=$(openssl pkey -in "$tmp/resp.pem" -pubout 2>/dev/null | grep -v -- '-----' | tr -d '\n')
  rm -rf "$tmp"
  ( umask 077
    cat > secrets.env <<EOF
# AIupOPC 社区，$(date +%F) 生成。请保密。
ADMIN_PASSWORD=$(rand_alnum 16)
MYSQL_ROOT_PASSWORD=$(rand_hex 16)
RUOYI_REDIS_PASSWORD=$(rand_hex 16)
JWT_SECRET=$(rand_hex 32)
API_REQUEST_PUBLIC_KEY=${req_pub}
API_REQUEST_PRIVATE_KEY=${req_priv}
API_RESPONSE_PUBLIC_KEY=${resp_pub}
API_RESPONSE_PRIVATE_KEY=${resp_priv}
NEWAPI_POSTGRES_PASSWORD=$(rand_hex 16)
NEWAPI_REDIS_PASSWORD=$(rand_hex 16)
NEWAPI_SESSION_SECRET=$(rand_hex 32)
NEWAPI_CRYPTO_SECRET=$(rand_hex 32)
AIGC_USER=aigc
AIGC_PASSWORD=$(rand_alnum 16)
EOF
  )
  echo "  已生成全新密钥（含新的接口加密 RSA 密钥对）"
else
  echo "  已存在，沿用"
fi
set -a; . ./config.env; . ./secrets.env; set +a

echo "[3] new-api"
( umask 077
  cat > newapi/.env <<EOF
NEW_API_VERSION=v1.0.0-rc.37
POSTGRES_PASSWORD=${NEWAPI_POSTGRES_PASSWORD}
REDIS_PASSWORD=${NEWAPI_REDIS_PASSWORD}
SESSION_SECRET=${NEWAPI_SESSION_SECRET}
CRYPTO_SECRET=${NEWAPI_CRYPTO_SECRET}
EOF
)
docker network inspect edge >/dev/null 2>&1 || docker network create edge >/dev/null
(cd newapi && docker compose up -d --pull never --wait --wait-timeout 180 >/dev/null 2>&1)
echo "  状态: $(docker exec newapi-new-api-1 wget -qO- http://localhost:3000/api/status | grep -o '"success":[a-z]*' | head -1)"
echo "  表数量: $(docker exec newapi-postgres-1 psql -U newapi -d new-api -t -A -c "select count(*) from information_schema.tables where table_schema='public'")"

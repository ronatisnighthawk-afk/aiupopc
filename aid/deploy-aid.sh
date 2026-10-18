#!/usr/bin/env bash
# 部署 AI 短剧工坊（AID Studio，MIT 开源，https://github.com/gzxx-2025/aid-studio）到 /opt/aid。
#   源码：/opt/aid/src（git 仓库，升级时在里面 git pull 或切换版本标签）
#   构建：build/Dockerfile.build（jar + 后台 + 用户端）、build/Dockerfile.runtime（JDK17 + FFmpeg + 中文字体）
#   数据：/opt/aid/data（MySQL、Redis、上传文件、日志、产物）
# 用法：bash /opt/aid/deploy-aid.sh          可重复执行；数据库与管理员只在第一次初始化
set -euo pipefail
A=/opt/aid
E=/opt/edge/caddy
cd "$A"
log() { echo "$(date +%T) $*"; }

log "[0] 随机密钥（缺的才生成，只追加不覆盖）"
( umask 077; touch secrets.env )
for name in MYSQL_ROOT_PASSWORD DB_PASSWORD REDIS_PASSWORD TOKEN_SECRET ADMIN_PASSWORD ADMIN_ENTRY_CODE; do
  if ! grep -q "^${name}=" secrets.env; then
    case "$name" in
      TOKEN_SECRET) value=$(openssl rand -hex 32) ;;
      ADMIN_ENTRY_CODE) value=$(openssl rand -hex 6) ;;
      ADMIN_PASSWORD) value=$(openssl rand -base64 24 | tr -dc 'A-Za-z0-9' | head -c 16) ;;
      *) value=$(openssl rand -hex 16) ;;
    esac
    echo "${name}=${value}" >> secrets.env
    log "  已生成 ${name}"
  fi
done
set -a
. ./secrets.env
set +a
(
  umask 077
  cat > .env <<EOF
MYSQL_ROOT_PASSWORD=${MYSQL_ROOT_PASSWORD}
DB_PASSWORD=${DB_PASSWORD}
REDIS_PASSWORD=${REDIS_PASSWORD}
TOKEN_SECRET=${TOKEN_SECRET}
EOF
)
mkdir -p data/app data/uploadPath data/uploadPath-private data/logs data/updater data/config/nginx-managed

log "[1] 构建产物（服务端 jar、后台管理端、用户端），版本 $(cat src/version 2>/dev/null || echo unknown)"
# 本机没有 buildx：用 docker compose build（走内置 BuildKit），直接 docker build 会退回不支持缓存挂载的旧构建器
docker compose -f build/compose.build.yaml build artifacts
cid=$(docker create aid/artifacts:latest)
rm -rf data/app.new && mkdir data/app.new
docker cp "$cid:/out/." data/app.new/
docker rm "$cid" > /dev/null
# 产物目录被容器以目录方式挂载：在原目录里替换内容（保持 inode），随后重启容器生效
find data/app -mindepth 1 -maxdepth 1 -exec rm -rf {} +
cp -a data/app.new/. data/app/
rm -rf data/app.new
log "  产物：$(du -sh data/app/aid-admin.jar | cut -f1) jar、后台 $(find data/app/admin-dist -type f | wc -l) 个文件、用户端 $(find data/app/web-dist -type f | wc -l) 个文件"

log "[2] 运行镜像"
docker compose -f build/compose.build.yaml build runtime

log "[3] 数据库与缓存"
first_init=0
[ -d data/mysql-data/aid ] || first_init=1
docker compose up -d mysql redis
if [ "$first_init" = 1 ]; then
  log "  首次启动，导入初始化脚本（几分钟）"
  for _ in $(seq 1 120); do
    docker compose logs mysql 2>/dev/null | grep "MySQL init process done" > /dev/null && break
    sleep 5
  done
fi
for _ in $(seq 1 60); do
  docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot -N aid -e "select count(*) from aid_config"' < /dev/null > /dev/null 2>&1 && break
  sleep 3
done

if [ ! -f .admin-initialized ]; then
  log "  首次初始化：管理员强密码、后台访问码、站点品牌"
  hash=$(ADMIN_PASSWORD="$ADMIN_PASSWORD" python3 -c 'import bcrypt, os; print(bcrypt.hashpw(os.environ["ADMIN_PASSWORD"].encode(), bcrypt.gensalt(10)).decode().replace("$2b$", "$2a$", 1))')
  docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot --default-character-set=utf8mb4 aid' <<SQL
update sys_user set password = '${hash}' where user_name = 'admin';
update aid_config set config_value = 'true' where category = 'admin_entry' and config_name = 'enabled';
update aid_config set config_value = '${ADMIN_ENTRY_CODE}' where category = 'admin_entry' and config_name = 'access_code';
update aid_config set config_value = 'AIupOPC 短剧工坊' where category = 'basic' and config_name = 'site_name';
update aid_config set config_value = 'AI 短剧、漫剧与影视创作全流程：剧本、角色与场景、分镜、图片、视频、配音一站完成' where category = 'basic' and config_name = 'site_description';
update aid_config set config_value = 'AI短剧,AI漫剧,AIGC,分镜,视频生成,AIupOPC' where category = 'basic' and config_name = 'site_keywords';
-- 官方示例里的客服二维码是 AID 公司自己的，且图片在官方资产包里；清空后由运营在后台上传自己的
update aid_config set config_value = '' where category = 'basic' and config_name = 'exchange_image_url';
SQL
  touch .admin-initialized
fi

log "[4] 启动"
# nginx 镜像只执行有执行权限的启动脚本；源码里的 docker-start.sh 没有 +x，不补的话会退回默认站点
chmod 755 src/deploy/nginx/docker-start.sh
docker compose up -d
# 容器早已存在时，换了产物要重启：服务端才会加载新 jar；aid-web、aid-nginx 单独挂载了 web-dist、admin-dist，
# 这两个目录在更新时会重建（换了 inode），不重启的话容器里看到的还是已删除的旧目录，访问会 403
docker compose restart aid-server aid-web aid-nginx > /dev/null
ok=0
for _ in $(seq 1 60); do
  if [ "$(docker inspect -f '{{.State.Health.Status}}' "$(docker compose ps -q aid-server)")" = healthy ]; then ok=1; break; fi
  sleep 5
done
[ "$ok" = 1 ] && log "  服务端已就绪" || { log "  服务端没有在 5 分钟内就绪，最近日志："; docker compose logs --tail 60 aid-server; exit 1; }
docker compose up -d > /dev/null
docker compose ps --format "table {{.Service}}\t{{.Status}}"

log "[5] 网关（drama / drama-ops 解析生效后才接入，避免证书申请反复失败）"
resolves() {
  local ns
  for ns in $(dig +short NS aiupopc.cn) 119.29.29.29 8.8.8.8; do
    dig +short +time=3 +tries=1 @"$ns" "$1" A 2>/dev/null | grep -qx 123.57.78.74 && return 0
  done
  return 1
}
if resolves drama.aiupopc.cn && resolves drama-ops.aiupopc.cn; then
  if ! grep -q "^drama.aiupopc.cn {" "$E/Caddyfile"; then
    backup="$E/Caddyfile.bak-$(date +%Y%m%d%H%M%S)"
    cp -p "$E/Caddyfile" "$backup"
    # Caddyfile 是单文件挂载：追加写入，保持 inode 不变
    cat >> "$E/Caddyfile" <<'EOF'

# AI 短剧工坊（AID Studio，/opt/aid）：用户端与后台管理端
drama.aiupopc.cn {
	encode zstd gzip
	reverse_proxy aid-nginx:80
}

drama-ops.aiupopc.cn {
	encode zstd gzip
	reverse_proxy aid-nginx:8090
}
EOF
    if ! docker exec caddy-caddy-1 caddy validate --config /etc/caddy/Caddyfile --adapter caddyfile > /tmp/caddy-validate.log 2>&1; then
      cat "$backup" > "$E/Caddyfile"
      echo "  Caddy 配置校验失败，已还原" >&2
      tail -5 /tmp/caddy-validate.log >&2
      exit 1
    fi
    docker exec caddy-caddy-1 caddy reload --config /etc/caddy/Caddyfile --adapter caddyfile
  fi
  for host in drama.aiupopc.cn drama-ops.aiupopc.cn; do
    code=000
    for _ in $(seq 1 20); do
      code=$(curl -s -o /dev/null -w "%{http_code}" --max-time 8 "https://$host/" || true)
      [ "$code" != 000 ] && break
      sleep 3
    done
    log "  https://$host -> $code"
  done
else
  log "  drama / drama-ops 解析还没生效，先跳过；加好解析后重跑本脚本即可"
fi

log "[6] ACCESS.txt"
(
  umask 077
  cat > ACCESS.txt <<EOF
AI 短剧工坊（AID Studio $(cat src/version 2>/dev/null)，/opt/aid）

用户端：      https://drama.aiupopc.cn
后台管理端：  https://drama-ops.aiupopc.cn/${ADMIN_ENTRY_CODE}    admin / ${ADMIN_PASSWORD}
              （后台只认带访问码的地址；登录后请在后台改成你自己的密码）

重新部署 / 升级：cd /opt/aid/src && git pull（或切到发布标签），然后 bash /opt/aid/deploy-aid.sh
所有随机密码见 secrets.env。本文件不要外发。
EOF
)
echo "AID-DONE $(date +%T)"

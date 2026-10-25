#!/usr/bin/env bash
# 异地备份：把 /opt/backups 里的每日、每周、每小时备份逐个打包加密，同步到北京服务器 39.107.190.228
# （专用用户 aiupbak，只能写 /opt/offsite/aiupopc/backups：它的 authorized_keys 用 rrsync -wo 限定了目录、只许 123.57.78.74 连）。
# 由 backup-hourly.sh 每小时调用。
# 加密：openssl AES-256-CBC + PBKDF2，口令文件 /root/.offsite-pass（600）。口令必须另存一份在你自己手里，
# 这台服务器整机丢失时只有它能解开异地备份。查看：cat /root/.offsite-pass
# 解密一个包：openssl enc -d -aes-256-cbc -pbkdf2 -iter 200000 -pass file:口令文件 -in daily-2026-10-25.tar.enc | tar -x
# 两边保留的内容一致：本机过期删掉的，异地也删。
set -euo pipefail
R=/opt/backups
S=$R/offsite
PASS=/root/.offsite-pass
KEY=/root/.ssh/offsite_ed25519
DEST=aiupbak@39.107.190.228:
mkdir -p "$S"
chmod 700 "$S"
log() { echo "$(date '+%F %T') $*"; }
[ -s "$PASS" ] || { echo "没有加密口令文件 $PASS" >&2; exit 1; }

# 源目录比密文新（或还没加密过）才重新打包
encrypt() { # 源目录 密文
  local src=$1 out=$2
  if [ ! -f "$out" ] || [ -n "$(find "$src" -newer "$out" -print -quit)" ]; then
    tar -C "$(dirname "$src")" -cf - "$(basename "$src")" \
      | openssl enc -aes-256-cbc -pbkdf2 -iter 200000 -salt -pass "file:$PASS" -out "$out.tmp"
    mv -f "$out.tmp" "$out"
  fi
}
keep=()
for kind in daily weekly hourly; do
  for d in "$R/$kind"/*/; do
    [ -d "$d" ] || continue
    name="$kind-$(basename "$d").tar.enc"
    encrypt "${d%/}" "$S/$name"
    keep+=("$name")
  done
done
# 本机已过期删除的备份，密文也删
for f in "$S"/*.tar.enc; do
  [ -f "$f" ] || continue
  printf '%s\n' "${keep[@]}" | grep -qx "$(basename "$f")" || rm -f "$f"
done

rsync -a --delete -e "ssh -i $KEY -o BatchMode=yes -o ConnectTimeout=20 -o StrictHostKeyChecking=accept-new" "$S/" "$DEST"
{ echo "time=$(date '+%F %T')"; echo "files=${#keep[@]}"; echo "size=$(du -sh "$S" | cut -f1)"; } > "$R/LAST_OFFSITE"
log "异地同步：${#keep[@]} 个加密包（$(du -sh "$S" | cut -f1)）→ 39.107.190.228:/opt/offsite/aiupopc/backups"

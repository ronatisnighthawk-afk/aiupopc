#!/usr/bin/env bash
# 灵感广场发布审核 + AI 生成标识 端到端测试（不花钱，不调用任何模型）。
# 在创作平台里造一个测试作者和一条「已生成」的测试作品（本地 ffmpeg 合成 2 秒测试画面并补写隐式标识），
# 走真实接口：作者发布 → 广场看不到 → 管理员通过 → 广场可见、同步进园区作品展厅 → 管理员撤下 → 展厅下架、作者看到原因
# → 再提交 → 作者撤回。2026-10-26（2A）起发布前要确认作者是门户成员，所以测试作者是园区版库里临时建的一个账号。
# 结束（包括中途失败）时删除测试作者（创作平台和园区版两边）、测试作品和文件、展厅记录。会话 Cookie 只放在变量里，不打印。
# 用法：bash review-e2e.sh（先跑过一次 sso-e2e.sh park，保证园区版管理员在创作平台里有账号）
set -euo pipefail
B=/opt/aiupopc
set -a; . "$B/config.env"; set +a
S=https://${AIGC_HOST}
cd /opt/aiupopc-platform/aigc
# 园区版里的临时测试作者（用户ID 固定，结束时删除）
PORTAL_UID=1779999999999999901
TEST_UID=park:$PORTAL_UID
park_sql() { (cd /opt/aiupopc/ruoyi && docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot -N --default-character-set=utf8mb4 ry-vue') <<< "$1"; }
showroom() { park_sql "select ifnull(max(audit_status), '无') from portal_work where source = 'aigc' and source_ref = '$JOB'"; }

pyx() { docker compose exec -T studio python - "$@"; }
j() { python3 -c "import json,sys; d=json.load(sys.stdin); $1"; }

cleanup() {
  [ -n "${JOB:-}" ] && park_sql "delete from portal_work where source = 'aigc' and source_ref = '$JOB'" || true
  park_sql "delete from sys_user where user_id = $PORTAL_UID" || true
  pyx "$TEST_UID" <<'PY' || true
import sys
from app import store, media
uid = sys.argv[1]
with store._lock, store._conn() as c:
    rows = c.execute("SELECT id, video_file, poster_file FROM jobs WHERE user_id = ?", (uid,)).fetchall()
    for r in rows:
        media.delete_files(r["video_file"], r["poster_file"])
    c.execute("DELETE FROM jobs WHERE user_id = ?", (uid,))
    c.execute("DELETE FROM users WHERE id = ?", (uid,))
print("== 清理：删除测试作品 %d 条、测试作者 1 个" % len(rows))
PY
}
trap cleanup EXIT

echo "== 准备：测试作者（园区版临时账号）+ 一条已生成的测试作品（本地合成，补写 AI 生成隐式标识）"
park_sql "insert ignore into sys_user (user_id, user_name, nick_name, user_type, password, status, del_flag, create_time, remark)
          values ($PORTAL_UID, 'review-e2e', '审核测试作者', 'sys_user', '', '0', '0', now(), 'review-e2e.sh 临时测试作者')"
read -r JOB VIDEO ADMIN < <(pyx "$TEST_UID" "$PORTAL_UID" <<'PY'
import json, subprocess, sys, time
from app import store, media
uid, portal_uid = sys.argv[1], sys.argv[2]
now = time.time()
with store._lock, store._conn() as c:
    c.execute("INSERT OR REPLACE INTO users (id, edition, portal_user_id, username, nickname, settled, is_admin, created_at)"
              " VALUES (?, 'park', ?, 'review-e2e', '审核测试作者', 0, 0, ?)", (uid, portal_uid, now))
    admin = c.execute("SELECT id FROM users WHERE is_admin = 1 AND edition = 'park' ORDER BY last_login_at DESC LIMIT 1").fetchone()
name = media.random_name(".mp4")
subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "lavfi", "-i", "testsrc=size=640x360:rate=24:duration=2",
                "-f", "lavfi", "-i", "sine=frequency=440:duration=2", "-c:v", "libx264", "-pix_fmt", "yuv420p",
                "-c:a", "aac", "-shortest", str(media.path_of(name))], check=True, capture_output=True)
job = store.create_job(user_id=uid, model="seedance-2-0-fast", label="测试", mode="t2v", prompt="审核流程测试：彩条测试画面",
                       params={"watermark": True}, inputs=[], status="succeeded", video_file=name)
labeled = media.add_aigc_label(media.path_of(name), job["id"])
poster = media.random_name(".jpg")
store.update_job(job["id"], poster_file=poster if media.make_poster(media.path_of(name), media.path_of(poster)) else None,
                 width=640, height=360, duration=2.0)
print(job["id"], name, admin["id"] if admin else "-")
print("  补写标识:", "成功" if labeled else "失败", file=sys.stderr)
PY
)
echo "  测试作品 $JOB，管理员账号 $ADMIN"
[ "$ADMIN" != "-" ] || { echo "  创作平台里还没有园区版管理员，先跑 sso-e2e.sh park"; exit 1; }

echo "== 成片里的 AI 生成隐式标识（ffprobe）"
pyx "$VIDEO" <<'PY'
import json, subprocess, sys
from app import media
p = media.path_of(sys.argv[1])
fmt = json.loads(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format_tags", "-of", "json", str(p)],
                                capture_output=True, text=True, check=True).stdout)["format"]
tags = {k.lower(): v for k, v in (fmt.get("tags") or {}).items()}
label = json.loads(tags.get("aigc") or "{}")
print("  AIGC 标签:", label)
print("  comment:", tags.get("comment"))
head = p.read_bytes()[:65536]
print("  moov 在 mdat 之前（边下边播）:", 0 <= head.find(b"moov") < (head.find(b"mdat") if b"mdat" in head else 10**9))
ok = label.get("Label") == "1" and label.get("ContentProducer") and label.get("ProduceID")
print("  结论:", "符合（Label=1，含服务提供者与内容编号）" if ok else "缺少标识！")
PY

mint() { docker compose exec -T studio python -c "import sys; from app import auth; print(auth.issue(sys.argv[1]))" "$1" < /dev/null; }
OWNER=$(mint "$TEST_UID")
ADMINC=$(mint "$ADMIN")
as_owner() { curl -s -b "aiup_studio=$OWNER" "$@"; }
as_admin() { curl -s -b "aiup_studio=$ADMINC" "$@"; }
post_json() { curl -s -H 'Content-Type: application/json' "$@"; }
in_gallery() {
  curl -s "$S/api/gallery" | j "print(any(x['id'] == '$JOB' for x in d['jobs']))"
}

echo "== 作者发布"
post_json -b "aiup_studio=$OWNER" -d '{"value":true}' "$S/api/jobs/$JOB/publish" | j "print('  返回:', d)"
echo "  广场里能看到: $(in_gallery)（应为 False）"
echo "  公开详情: HTTP $(curl -s -o /dev/null -w '%{http_code}' "$S/api/gallery/$JOB")（应为 404）"
as_owner "$S/api/jobs/$JOB" | j "print('  作者看到:', {k: d[k] for k in ('published', 'review_status', 'review_note')})"

echo "== 权限"
echo "  未登录查审核列表: HTTP $(curl -s -o /dev/null -w '%{http_code}' "$S/api/admin/reviews")（应为 401）"
echo "  普通用户查审核列表: HTTP $(as_owner -o /dev/null -w '%{http_code}' "$S/api/admin/reviews")（应为 403）"
echo "  普通用户审核: HTTP $(post_json -b "aiup_studio=$OWNER" -o /dev/null -w '%{http_code}' -d '{"approve":true}' "$S/api/admin/jobs/$JOB/review")（应为 403）"
EDU_S=https://$(grep -oP '^EDU_AIGC_HOST=\K.*' /opt/aiupopc-platform/aigc/.env || echo edu-studio.aiupopc.cn)
echo "  园区版管理员会话拿到校园版地址: HTTP $(curl -s -o /dev/null -w '%{http_code}' -b "aiup_studio=$ADMINC" "$EDU_S/api/admin/reviews")（应为 401，两个版本会话互不通用）"

echo "== 管理员"
as_admin "$S/api/me" | j "print('  /api/me 待审核角标:', d.get('pending_reviews'), '管理员:', d.get('admin'))"
as_admin "$S/api/admin/reviews?status=pending" | j "
mine = [x for x in d['jobs'] if x['id'] == '$JOB']
print('  待审核列表: 共', len(d['jobs']), '条，pending =', d['pending'])
print('  测试作品:', {k: mine[0][k] for k in ('author', 'edition', 'review_status', 'mode_label')} if mine else '不在列表里！')"
post_json -b "aiup_studio=$ADMINC" -d '{"approve":true}' "$S/api/admin/jobs/$JOB/review" | j "print('  通过:', d)"
echo "  广场里能看到: $(in_gallery)（应为 True）"
echo "  公开详情: HTTP $(curl -s -o /dev/null -w '%{http_code}' "$S/api/gallery/$JOB")（应为 200）"
sleep 2
echo "  园区作品展厅里的状态: $(showroom)（应为 1 = 已公开）"
as_admin "$S/api/admin/reviews?status=approved" | j "print('  已通过列表里有测试作品:', any(x['id'] == '$JOB' for x in d['jobs']))"

echo "== 管理员撤下（驳回并写原因）"
post_json -b "aiup_studio=$ADMINC" -d '{"approve":false,"note":"测试：画面与提示词不符"}' "$S/api/admin/jobs/$JOB/review" | j "print('  撤下:', d)"
echo "  广场里能看到: $(in_gallery)（应为 False）"
sleep 2
echo "  园区作品展厅里的状态: $(showroom)（应为 3 = 已下架）"
as_owner "$S/api/jobs/$JOB" | j "print('  作者看到:', {k: d[k] for k in ('published', 'review_status', 'review_note')})"
as_admin "$S/api/admin/reviews?status=rejected" | j "print('  未通过列表里有测试作品:', any(x['id'] == '$JOB' for x in d['jobs']))"

echo "== 作者修改后再提交，然后又撤回"
post_json -b "aiup_studio=$OWNER" -d '{"value":true}' "$S/api/jobs/$JOB/publish" | j "print('  再次提交:', d)"
as_admin "$S/api/me" | j "print('  待审核角标:', d.get('pending_reviews'))"
post_json -b "aiup_studio=$OWNER" -d '{"value":false}' "$S/api/jobs/$JOB/publish" | j "print('  撤回:', d)"
as_admin "$S/api/me" | j "print('  待审核角标:', d.get('pending_reviews'))"
echo "  对已撤回的作品做审核: HTTP $(post_json -b "aiup_studio=$ADMINC" -o /dev/null -w '%{http_code}' -d '{"approve":true}' "$S/api/admin/jobs/$JOB/review")（应为 404）"

echo "== 前端页面"
echo "  /review: HTTP $(curl -s -o /dev/null -w '%{http_code}' "$S/review")"
curl -s "$S/" | grep -o 'assets/index-[A-Za-z0-9_-]*\.js' | head -1 | while read -r js; do
  curl -s "$S/$js" | grep -c '作品审核' | sed 's/^/  入口脚本里的「作品审核」出现次数: /'
done

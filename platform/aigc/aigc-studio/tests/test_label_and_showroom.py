"""生成标识与展厅同步补推。不连门户、不生成真实视频。"""
import asyncio
import os
import sys
import tempfile
import unittest
from pathlib import Path

os.environ["STUDIO_DATA"] = tempfile.mkdtemp(prefix="aigc-test-")
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from app import config, media, portal, presets, showroom, store  # noqa: E402
from app.main import _public_job  # noqa: E402


def _touch(job_id, ts):
    with store._lock, store._conn() as c:
        c.execute("UPDATE jobs SET updated_at = ? WHERE id = ?", (ts, job_id))


class LabelTests(unittest.TestCase):
    def test_watermark_cannot_be_turned_off(self):
        payload = presets.build_payload(
            "doubao-seedance-2-0-fast-260128",
            "t2v",
            {"prompt": "海边日出", "duration": 5, "watermark": False, "audio": False,
             "ratio": "16:9", "resolution": "720p"},
            {},
        )
        self.assertIs(payload["metadata"]["watermark"], True)

    def test_implicit_label_fields(self):
        body = media.aigc_label_payload("job123")
        self.assertEqual(body["Label"], "1")
        self.assertEqual(body["ContentProducer"], config.AIGC_PRODUCER)
        self.assertEqual(body["ProduceID"], "job123")
        self.assertEqual(body["ContentPropagator"], config.AIGC_PRODUCER)
        self.assertEqual(body["PropagateID"], "job123")
        args = media.aigc_label_args("job123")
        self.assertIn("AIGC=", args[1])
        self.assertIn("AI 生成", args[3])

    def test_public_marks_only_after_success(self):
        blank = media.public_marks({"id": "a", "status": "failed"})
        self.assertEqual(blank["aigc_label"], "")
        marks = media.public_marks({"id": "job1", "status": "succeeded"})
        self.assertEqual(marks["aigc_label"], "AI 生成")
        self.assertEqual(marks["aigc_label_title"], "本内容由人工智能生成")
        self.assertIn("AIGC 创作平台使用 AI 生成", marks["aigc_note"])
        self.assertEqual(marks["aigc_produce_id"], "job1")
        self.assertEqual(marks["aigc_producer"], config.AIGC_PRODUCER)

    def test_file_label_roundtrip(self):
        src = config.FILES / "plain.mp4"
        # 极短样片，只用来确认元数据写得进去、读得回来
        import subprocess
        subprocess.run(
            ["ffmpeg", "-y", "-loglevel", "error", "-f", "lavfi", "-i", "color=c=black:s=64x64:d=0.2",
             "-f", "lavfi", "-i", "anullsrc=channel_layout=stereo:sample_rate=44100",
             "-shortest", "-c:v", "libx264", "-pix_fmt", "yuv420p", "-c:a", "aac", str(src)],
            check=True, capture_output=True,
        )
        self.assertFalse(media.label_matches(src, "job123"))
        self.assertTrue(media.add_aigc_label(src, "job123"))
        self.assertTrue(media.label_matches(src, "job123"))
        # 已经写对的不再重编码，仍然算成功
        self.assertTrue(media.add_aigc_label(src, "job123"))
        self.assertFalse(media.add_aigc_label(config.FILES / "missing.mp4", "job123"))


class ShowroomTests(unittest.TestCase):
    def setUp(self):
        store.init()
        with store._lock, store._conn() as c:
            c.execute("DELETE FROM jobs")
            c.execute("DELETE FROM users")
        showroom._worker = None
        showroom._queue = None
        self._portals = dict(config.PORTALS)
        config.PORTALS.clear()
        config.PORTALS["park"] = {
            "edition": "park", "portal_url": "https://park.example", "portal_api": "http://park-api",
            "sso_secret": "s", "public_url": "https://park-studio.example",
        }
        config.PORTALS["edu"] = {
            "edition": "edu", "portal_url": "https://edu.example", "portal_api": "http://edu-api",
            "sso_secret": "s", "public_url": "https://edu-studio.example",
        }
        self._sync = portal.sync_work
        self.calls = []
        self.works = {}

        async def fake(edition, payload):
            self.calls.append((edition, dict(payload)))
            if payload.get("jobId") in self.fail:
                raise self.fail[payload["jobId"]]
            jid = payload["jobId"]
            if payload.get("action") == "withdraw":
                row = self.works.get(jid)
                if row:
                    row["status"] = "3"
                return {"workId": (row or {}).get("workId")}
            row = self.works.setdefault(jid, {"workId": str(500 + len(self.works) + 1), "status": "1"})
            row["status"] = "1"
            return {"workId": row["workId"]}

        self.fail = {}
        portal.sync_work = fake
        self.user = store.upsert_user(
            {"userId": "15", "platformUserId": "15", "nickName": "测", "userName": "t"}, "ai")

    def tearDown(self):
        portal.sync_work = self._sync
        config.PORTALS.clear()
        config.PORTALS.update(self._portals)
        showroom._worker = None
        showroom._queue = None

    def job(self, prompt, **fields):
        base = dict(
            user_id=self.user["id"], model="doubao-seedance-2-0-fast-260128", label="Seedance 2.0 Fast",
            mode="t2v", prompt=prompt, params={"ratio": "16:9"}, inputs=[], status="succeeded", duration=5,
            published=1, review_status="approved", publish_target="park", showroom_status="",
        )
        base.update(fields)
        return store.create_job(**base)

    def test_pending_covers_crash_window_not_only_failed(self):
        fresh = self.job("刚审核通过还没写上状态")
        failed = self.job("同步失败", showroom_status="failed")
        stale = self.job("撤回后进程停了", published=0, review_status="", showroom_status="synced")
        done = self.job("已经同步", showroom_status="synced")
        private = self.job("从没发过", published=0, review_status="", showroom_status="")
        withdrawn = self.job("已经下架", published=0, review_status="", showroom_status="withdrawn")
        ids = {j["id"] for j in store.showroom_pending()}
        self.assertEqual(ids, {fresh["id"], failed["id"], stale["id"]})
        self.assertNotIn(done["id"], ids)
        self.assertNotIn(private["id"], ids)
        self.assertNotIn(withdrawn["id"], ids)

    def test_publish_sets_synced_and_is_idempotent(self):
        job = self.job("E2E-展厅 作品 1：海边日出", poster_file="p.jpg", video_file="v.mp4")

        async def run():
            self.assertEqual(await showroom.sync_job(job, *showroom.action_for(job)), "ok")
            self.assertEqual(await showroom.sync_job(store.get_job(job["id"]), *showroom.action_for(store.get_job(job["id"]))), "ok")

        asyncio.run(run())
        saved = store.get_job(job["id"])
        # 与 showroom-e2e「AIGC 记下已同步」一致
        self.assertEqual(saved["showroom_status"], "synced")
        self.assertEqual(saved["showroom_error"], "")
        self.assertEqual(saved["showroom_work_id"], "501")
        self.assertEqual(len(self.works), 1)
        edition, payload = self.calls[0]
        self.assertEqual(edition, "park")
        self.assertEqual(payload["action"], "publish")
        self.assertEqual(payload["jobId"], job["id"])
        self.assertEqual(payload["platformUserId"], "15")
        self.assertEqual(payload["pageUrl"], "https://park-studio.example/work/%s" % job["id"])
        self.assertEqual(payload["modeLabel"], "文生视频")
        self.assertTrue(payload["coverUrl"].endswith("/files/p.jpg"))
        self.assertTrue(payload["mediaUrl"].endswith("/files/v.mp4"))
        self.assertEqual(self.calls[1][1]["jobId"], job["id"])
        self.assertEqual(self.works[job["id"]]["workId"], "501")

    def test_withdraw_and_next_success_flushes_others(self):
        stuck = self.job("上次失败", showroom_status="failed")
        current = self.job("这次通过")
        _touch(stuck["id"], 1)
        _touch(current["id"], 2)

        async def run():
            self.assertEqual(await showroom.sync_job(current, "publish", ""), "ok")
            # 下次同步成功时补推（门户申请摘要的同一做法）
            self.assertEqual(await showroom.flush(20), 1)

        asyncio.run(run())
        self.assertEqual(store.get_job(stuck["id"])["showroom_status"], "synced")
        self.assertEqual(store.get_job(current["id"])["showroom_status"], "synced")
        self.assertEqual({c[1]["jobId"] for c in self.calls}, {stuck["id"], current["id"]})

        async def withdraw():
            fresh = store.get_job(current["id"])
            store.update_job(current["id"], published=0, review_status="")
            fresh = store.get_job(current["id"])
            self.assertEqual(showroom.action_for(fresh)[0], "withdraw")
            self.assertEqual(await showroom.sync_job(fresh, *showroom.action_for(fresh)), "ok")

        asyncio.run(withdraw())
        self.assertEqual(store.get_job(current["id"])["showroom_status"], "withdrawn")
        self.assertEqual(self.works[current["id"]]["status"], "3")

    def test_portal_down_stops_same_edition_only(self):
        park_down = self.job("园区连不上", showroom_status="failed")
        edu_ok = self.job("校园还要推", publish_target="edu", showroom_status="failed")
        park_later = self.job("园区后面的", showroom_status="")
        _touch(park_down["id"], 1)
        _touch(edu_ok["id"], 2)
        _touch(park_later["id"], 3)
        self.fail[park_down["id"]] = portal.PortalError("连接门户失败：down", transient=True)

        async def run():
            return await showroom.flush(20)

        asyncio.run(run())
        called = [c[1]["jobId"] for c in self.calls]
        self.assertEqual(called, [park_down["id"], edu_ok["id"]])
        self.assertEqual(store.get_job(park_down["id"])["showroom_status"], "failed")
        self.assertEqual(store.get_job(edu_ok["id"])["showroom_status"], "synced")
        self.assertEqual(store.get_job(park_later["id"])["showroom_status"], "")

    def test_business_error_does_not_block_the_queue(self):
        bad = self.job("作者不在这个社区", showroom_status="failed")
        nxt = self.job("下一件")
        _touch(bad["id"], 1)
        _touch(nxt["id"], 2)
        self.fail[bad["id"]] = portal.PortalError("作者在本社区还没有账号")

        async def run():
            return await showroom.flush(20)

        asyncio.run(run())
        self.assertEqual(store.get_job(bad["id"])["showroom_status"], "failed")
        self.assertIn("还没有账号", store.get_job(bad["id"])["showroom_error"])
        self.assertEqual(store.get_job(nxt["id"])["showroom_status"], "synced")

    def test_worker_flushes_after_success(self):
        stuck = self.job("等补推", showroom_status="failed")
        current = self.job("刚通过")
        _touch(stuck["id"], 1)
        _touch(current["id"], 2)

        async def run():
            showroom.start()
            showroom.schedule(current["id"])
            await asyncio.wait_for(showroom._queue.join(), 5)
            showroom._worker.cancel()

        asyncio.run(run())
        self.assertEqual(store.get_job(current["id"])["showroom_status"], "synced")
        self.assertEqual(store.get_job(stuck["id"])["showroom_status"], "synced")

    def test_public_job_hides_sync_error_on_gallery(self):
        job = self.job("公开作品", showroom_status="failed", showroom_error="连接门户失败")
        owner = _public_job(job)
        self.assertEqual(owner["aigc_label"], "AI 生成")
        self.assertEqual(owner["showroom_status"], "failed")
        self.assertEqual(owner["showroom_error"], "连接门户失败")
        public = _public_job(job, {job["user_id"]: "测"})
        self.assertEqual(public["aigc_label"], "AI 生成")
        self.assertNotIn("showroom_error", public)
        self.assertEqual(public["author"], "测")
        self.assertEqual(public["inputs"], [])

    def test_unlabeled_videos_wait_for_startup_retry(self):
        pending = self.job("待补写", video_file="a.mp4", aigc_labeled=0)
        done = self.job("已写", video_file="b.mp4", aigc_labeled=1)
        missing = self.job("没落盘", video_file="", aigc_labeled=0)
        ids = {j["id"] for j in store.unlabeled_videos()}
        self.assertEqual(ids, {pending["id"]})
        self.assertNotIn(done["id"], ids)
        self.assertNotIn(missing["id"], ids)


if __name__ == "__main__":
    unittest.main()

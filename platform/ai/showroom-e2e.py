#!/usr/bin/env python3
"""AIGC 作品进门户作品展厅（路线图第二步 2A）端到端测试（在服务器上跑，不生成真实视频，不花钱）。

用法：python3 /opt/aiupopc-platform/showroom-e2e.py
用临时手机号 13800000015：在 AI 平台注册，统一登录到园区版（不进校园版），再经 ai-studio 单点登录 AIGC。
在 AIGC 库里直接放三件「已生成成功」的测试作品，覆盖：
  作品默认私有；AI 平台的用户发布时选园区或校园；没加入的社区不能发；
  审核前不出现在展厅；审核通过 → 同步进园区版 portal_work（来源 AIGC、作者是本人、链接到作品页）并在展厅公开；
  驳回的不出现；作者撤回后展厅下架；园区里不能改 AIGC 同步来的作品；AI 平台「我的作品」看得到发布进度。
审核用的管理员身份只临时给测试账号（AIGC 库 users.is_admin），结束时删除测试作品、测试账号、展厅记录。
"""
import json
import secrets
import subprocess
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

from e2e_common import Site, central_login, cleanup_phone, env_value

PHONE = "13800000015"
PASSWORD = "Test@" + secrets.token_hex(4)
MARK = "E2E-展厅"
AIGC_DIR = "/opt/aiupopc-platform/aigc"

results = []
ai, park, edu = Site("ai"), Site("park"), Site("edu")
AI_STUDIO = env_value("/opt/aiupopc-platform/config.env", "AIGC_HOST")
PARK_STUDIO = env_value("/opt/aiupopc/config.env", "AIGC_HOST")


def check(name, ok, detail=""):
    results.append(bool(ok))
    print("  %s %s%s" % ("✓" if ok else "✗", name, ("  (" + str(detail)[:200] + ")") if detail != "" else ""))
    return ok


def studio_py(code):
    """在 AIGC 容器里跑一段 Python（直接读写 AIGC 的库）"""
    out = subprocess.run(["docker", "compose", "exec", "-T", "studio", "python", "-c", code], cwd=AIGC_DIR,
                         capture_output=True, text=True, stdin=subprocess.DEVNULL)
    return out.stdout.strip()


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


def studio_login(host, ticket):
    opener = urllib.request.build_opener(NoRedirect)
    url = "https://%s/auth/callback?%s" % (host, urllib.parse.urlencode({"ticket": ticket, "next": "/"}))
    try:
        resp = opener.open(url, timeout=30)
        headers = resp.headers
    except urllib.error.HTTPError as e:
        headers = e.headers
    return next((c.split(";", 1)[0] for c in headers.get_all("Set-Cookie") or [] if c.startswith("aiup_studio=")), "")


def studio(host, method, path, cookie="", body=None):
    req = urllib.request.Request("https://%s%s" % (host, path), method=method,
                                 data=None if body is None else json.dumps(body).encode(),
                                 headers={"Cookie": cookie, "Content-Type": "application/json", "User-Agent": "showroom-e2e"})
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            return resp.status, json.loads(resp.read().decode() or "{}")
    except urllib.error.HTTPError as e:
        try:
            return e.code, json.loads(e.read().decode() or "{}")
        except ValueError:
            return e.code, {}


def portal_work(job_id):
    row = park.sql("select concat(work_id, '|', audit_status, '|', ifnull(create_by, ''), '|', ifnull(link_url, ''), '|', ifnull(source, '')) "
                   "from portal_work where source = 'aigc' and source_ref = '%s'" % job_id)
    if not row:
        return None
    p = row.split("|")
    return {"workId": p[0], "status": p[1], "createBy": p[2], "link": p[3], "source": p[4]}


def wait_work(job_id, status, seconds=15):
    for _ in range(seconds * 2):
        w = portal_work(job_id)
        if w and w["status"] == status:
            return w
        time.sleep(0.5)
    return portal_work(job_id)


def main():
    print("[AIGC 作品展厅] ai-studio %s → 园区版 %s" % (AI_STUDIO, park.host))
    reg, ai_token = ai.register_and_login(PHONE, PASSWORD)
    check("测试账号在 AI 平台注册登录", bool(ai_token), reg.get("msg"))
    if not ai_token:
        return
    pid = ai.user_id(PHONE)
    res, park_token = central_login(ai, ai_token, park)
    check("统一登录到园区版（成为园区成员）", bool(park_token), res.get("msg"))
    park_uid = park.user_id(PHONE)

    res = ai.api("POST", "/portal/user/sso/ticket", token=ai_token)
    cookie = studio_login(AI_STUDIO, (res.get("data") or {}).get("ticket", ""))
    check("经 ai-studio 单点登录 AIGC", bool(cookie))
    if not cookie:
        return
    uid = "u:%s" % pid
    ids = studio_py(
        "from app import store\n"
        "ids = []\n"
        "for i in range(3):\n"
        "    j = store.create_job(user_id=%r, model='doubao-seedance-2-0-fast-260128', label='Seedance 2.0 Fast', mode='t2v',\n"
        "                         prompt='%s 作品 %%d：海边日出的延时镜头' %% (i + 1), params={'ratio': '16:9', 'resolution': '720p', 'duration': 5},\n"
        "                         inputs=[], status='succeeded', duration=5)\n"
        "    ids.append(j['id'])\n"
        "print(','.join(ids))" % (uid, MARK)).split(",")
    check("AIGC 里放了三件测试作品", len(ids) == 3 and all(ids), ids)
    if len(ids) != 3:
        return
    job1, job2, job3 = ids

    code, data = studio(AI_STUDIO, "GET", "/api/jobs/%s" % job1, cookie)
    check("作品默认私有（没发布）", code == 200 and not data.get("published"), data.get("published"))
    code, data = studio(AI_STUDIO, "POST", "/api/jobs/%s/publish" % job1, cookie, {"value": True})
    check("AI 平台的用户不选展厅不能发布", code == 400, data.get("detail"))
    code, data = studio(AI_STUDIO, "POST", "/api/jobs/%s/publish" % job2, cookie, {"value": True, "target": "edu"})
    check("没加入的社区（校园版）不能发布", code == 400 and "还没有加入" in (data.get("detail") or ""), data.get("detail"))
    code, data = studio(AI_STUDIO, "POST", "/api/jobs/%s/publish" % job1, cookie, {"value": True, "target": "park"})
    check("发布到园区作品展厅：进入待审", code == 200 and data.get("review_status") == "pending" and data.get("publish_target") == "park", data)
    studio(AI_STUDIO, "POST", "/api/jobs/%s/publish" % job3, cookie, {"value": True, "target": "park"})
    time.sleep(1)
    check("审核前展厅里没有", portal_work(job1) is None)

    # 审核要 AIGC 管理员：临时给测试账号
    studio_py("from app import store\nimport sqlite3\nc = sqlite3.connect(str(store.config.DB_PATH))\n"
              "c.execute('UPDATE users SET is_admin = 1 WHERE id = ?', (%r,))\nc.commit()" % uid)
    code, data = studio(AI_STUDIO, "POST", "/api/admin/jobs/%s/review" % job1, cookie, {"approve": True})
    check("审核通过", code == 200, data)
    w = wait_work(job1, "1")
    check("同步进园区版作品展厅：来源 AIGC、已公开、作者是本人", w is not None and w["status"] == "1" and w["source"] == "aigc"
          and w["createBy"] == str(park_uid), w)
    check("「打开作品」链接到 AIGC 作品页", w is not None and w["link"] == "https://%s/work/%s" % (PARK_STUDIO, job1), w and w["link"])
    code, data = studio(AI_STUDIO, "GET", "/api/jobs/%s" % job1, cookie)
    check("AIGC 记下已同步", data.get("showroom_status") == "synced", data.get("showroom_status"))
    res = park.api("GET", "/portal/open/work/list", params={"pageNum": 1, "pageSize": 100})
    rows = (res.get("data") or {}).get("rows") or []
    item = next((r for r in rows if w and str(r.get("workId")) == w["workId"]), None)
    check("园区展厅公开列表里有这件作品（带 AI 生成来源）", item is not None and item.get("source") == "aigc", item and item.get("title"))
    res = park.api("GET", "/portal/open/work/%s" % (w["workId"] if w else 0))
    check("作品详情可以打开", (res.get("data") or {}).get("source") == "aigc", res.get("msg"))
    code, data = studio(PARK_STUDIO, "GET", "/api/gallery/%s" % job1)
    check("AIGC 公开作品页的数据可以访问", code == 200 and data.get("id") == job1, code)

    code, data = studio(AI_STUDIO, "POST", "/api/admin/jobs/%s/review" % job3, cookie, {"approve": False, "note": "E2E 驳回"})
    time.sleep(1.5)
    check("驳回的作品不出现在展厅", code == 200 and portal_work(job3) is None, portal_work(job3))

    res = park.api("PUT", "/portal/user/work", {"workId": w["workId"] if w else "0", "title": "改个名", "workType": "1",
                                                "linkUrl": "https://example.com", "description": "E2E 测试：试着在门户里改 AIGC 同步来的作品"}, token=park_token)
    check("园区里不能改 AIGC 同步来的作品", res.get("code") != 200 and "AIGC" in (res.get("msg") or ""), res.get("msg"))

    res = ai.api("GET", "/portal/user/works", token=ai_token)
    works = {x.get("id"): x for x in (res.get("data") or {}).get("works") or []}
    check("AI 平台「我的作品」看得到三件作品和发布进度", set(ids) <= set(works)
          and works.get(job1, {}).get("publish_target") == "park" and works.get(job1, {}).get("page_url", "").endswith("/work/" + job1)
          and works.get(job3, {}).get("review_status") == "rejected", res.get("msg"))

    code, data = studio(AI_STUDIO, "POST", "/api/jobs/%s/publish" % job1, cookie, {"value": False})
    w = wait_work(job1, "3")
    check("作者撤回发布 → 展厅下架", code == 200 and w is not None and w["status"] == "3", w)
    res = park.api("GET", "/portal/open/work/list", params={"pageNum": 1, "pageSize": 100})
    check("下架后公开列表里没有了", all(str(r.get("workId")) != (w or {}).get("workId") for r in (res.get("data") or {}).get("rows") or []))
    globals()["_JOBS"] = ids


def cleanup():
    pid = ai.user_id(PHONE)
    if pid:
        uid = "u:%s" % pid
        studio_py("from app import store\nimport sqlite3\nc = sqlite3.connect(str(store.config.DB_PATH))\n"
                  "c.execute('DELETE FROM jobs WHERE user_id = ?', (%r,))\nc.execute('DELETE FROM users WHERE id = ?', (%r,))\nc.commit()" % (uid, uid))
    park.sql("delete from portal_work where source = 'aigc' and title like '%s%%'" % MARK)
    cleanup_phone(PHONE)


if __name__ == "__main__":
    cleanup()
    try:
        main()
    finally:
        cleanup()
    print("\n%d/%d 通过" % (sum(results), len(results)))
    sys.exit(0 if all(results) else 1)

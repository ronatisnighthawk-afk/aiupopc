#!/usr/bin/env python3
"""钱包与券补（路线图第二步 2A）端到端测试（在服务器上跑；门户需处于短信测试模式）。

用法：python3 /opt/aiupopc-platform/wallet-e2e.py
测试账号走统一认证（在 AI 平台注册，用平台票据登录到门户）：
  13800000011  园区版：入驻审核通过自动发券；批量发券、先券后余额、到期作废、算力券抵扣、申请中心、我的申请
  13800000012  校园版：学生认证通过自动发券（结果记在认证的额度发放状态上）
  13800000013  园区版第二个用户：它的提交会补推前一份申请，验证同一份申请不会重复发券
后台操作用临时角色（只给测试账号，结束时删除），不用任何管理员密码。用到的券种都是测试时临时新建的：
自动发放只在两次审核前后各开几秒，随即关闭；真实的券种、真实用户的余额都不动。
用量用「直接改测试账号在 Token 超市的 quota / used_quota」模拟（不调真实模型，不花钱）；
结束时删除测试账号、自动开通的 Token 账号、测试券和流水、临时券种和角色、测试申请。
覆盖：
  ① 临时开一条发放规则 → 入驻审核通过 / 学生认证通过各发一张券，余额增加，券记录正确；补推同一份申请不重复发
  ② 批量发放：按名单预览（没注册、格式不对的单列）、确认、进度、令牌只能用一次；按版本只预览
  ③ 先券后余额：消费先扣快到期的券，券剩余减少，余额总数 = 券剩余 + 兑换码余额
  ④ 到期作废：回收 = min(券剩余, 余额)，券补报表计入作废
  ⑤ 算力券：审批算力申请时抵扣，余额不够整笔不审；门户转来的申请也能找到申请人的券
  ⑥ 兑换码只在 AI 平台：控制台钱包页是 new-api 原版（不再注入换肤样式）；管理员未确认合规前不渲染兑换输入，充值链接指向 AI 平台「钱包与券」
  ⑦ 申请中心看得到四类（AI 办公咨询、算力申请、采购合作、入驻 / 学生认证），我的申请合在一起
"""
import json
import secrets
import subprocess
import sys
import time
import urllib.error
import urllib.request
from decimal import ROUND_DOWN, ROUND_HALF_UP, Decimal

import e2e_common
from e2e_common import Site, central_login, cleanup_phone, env_value

PHONE_A, PHONE_B, PHONE_C = "13800000011", "13800000012", "13800000013"
PASSWORD = "Test@" + secrets.token_hex(4)
MARK = "E2E-2A"
ROLE_ID = 1779900000000000001
REDEEM_CODE = "E2EW-ALLE-TTES-TAAA"
REDEEM_ID = 1779949999999999001
USD_TO_CNY = Decimal("6.8")
QUOTA_PER_USD = Decimal(500000)

PLATFORM_PERMS = ["portal:voucherRule:list", "portal:voucherRule:query", "portal:voucherRule:add", "portal:voucherRule:edit",
                  "portal:voucherRule:remove", "portal:voucherBatch:list", "portal:voucherBatch:query", "portal:voucherBatch:add",
                  "portal:voucher:list", "portal:voucher:query", "portal:voucher:edit", "portal:voucher:export", "portal:voucher:expire",
                  "portal:voucherReport:list", "portal:voucherReport:query", "portal:voucherReport:export",
                  "portal:applyCenter:list", "portal:applyCenter:query",
                  "portal:computeApply:list", "portal:computeApply:query", "portal:computeApply:audit"]

results = []
ai, park, edu = Site("ai"), Site("park"), Site("edu")
ops = park_ops = edu_ops = None
NEWAPI = "https://" + env_value("/opt/aiupopc-platform/config.env", "API_HOST")
NEWAPI_TOKEN = env_value("/opt/aiupopc-platform/secrets.env", "NEWAPI_ADMIN_TOKEN")


def check(name, ok, detail=""):
    results.append(bool(ok))
    print("  %s %s%s" % ("✓" if ok else "✗", name, ("  (" + str(detail)[:200] + ")") if detail != "" else ""))
    return ok


def ok(res):
    return isinstance(res, dict) and res.get("code") == 200


def quota_of(yuan):
    """与平台 PortalNewapiAccountService.fromYuan 一致：元 → 额度，向下取整"""
    return int((Decimal(str(yuan)) / USD_TO_CNY).quantize(Decimal("1E-10"), rounding=ROUND_DOWN) * QUOTA_PER_USD)


def yuan_of(quota):
    """与 toYuan 一致：额度 → 元，四位小数"""
    return (Decimal(quota) / QUOTA_PER_USD * USD_TO_CNY).quantize(Decimal("0.0001"), rounding=ROUND_HALF_UP)


def dec(value):
    return Decimal(str(value or 0))


def newapi_admin(method, path, body=None):
    req = urllib.request.Request(NEWAPI + path, method=method, data=None if body is None else json.dumps(body).encode(),
                                 headers={"Authorization": "Bearer " + NEWAPI_TOKEN, "New-Api-User": "1",
                                          "Content-Type": "application/json", "User-Agent": "wallet-e2e"})
    with urllib.request.urlopen(req, timeout=30) as resp:
        return json.loads(resp.read().decode())


def newapi_user(newapi_id):
    data = newapi_admin("GET", "/api/user/%s" % newapi_id).get("data") or {}
    return int(data.get("quota") or 0), int(data.get("used_quota") or 0)


def newapi_sql(statement):
    return subprocess.run(["docker", "compose", "exec", "-T", "postgres", "psql", "-U", "newapi", "-d", "new-api", "-At", "-c", statement],
                          cwd="/opt/aiupopc-platform/newapi", capture_output=True, text=True, stdin=subprocess.DEVNULL).stdout.strip()


def login(site, phone, password):
    """密码登录（重新登录后临时角色的权限才生效）"""
    site.clear_limits()
    uuid, answer = site.captcha()
    res = site.api("POST", "/auth/login", {"username": phone, "password": password, "code": answer, "uuid": uuid,
                                           "clientId": e2e_common.CLIENT_ID, "grantType": "password"}, encrypt=True)
    return (res.get("data") or {}).get("access_token")


def grant(site, user_id, perms):
    """临时角色：把需要的后台权限给测试账号（重新登录后生效，结束时删除）"""
    site.sql("insert ignore into sys_role (role_id, role_name, role_key, role_sort, data_scope, status, del_flag, create_time, remark) "
             "values (%d, 'E2E 钱包测试', 'e2e_wallet', 99, '5', '0', '0', now(), 'wallet-e2e 临时角色，测试结束删除')" % ROLE_ID)
    site.sql("insert ignore into sys_role_menu (role_id, menu_id) select %d, menu_id from sys_menu where perms in (%s)"
             % (ROLE_ID, ",".join("'%s'" % p for p in perms)))
    site.sql("insert ignore into sys_user_role (user_id, role_id) values (%s, %d)" % (user_id, ROLE_ID))
    return int(site.sql("select count(*) from sys_role_menu where role_id = %d" % ROLE_ID) or 0)


def revoke(site):
    site.sql("delete from sys_user_role where role_id = %d" % ROLE_ID)
    site.sql("delete from sys_role_menu where role_id = %d" % ROLE_ID)
    site.sql("delete from sys_role where role_id = %d" % ROLE_ID)


def rule_id(name):
    rid = ai.sql("select rule_id from portal_voucher_rule where rule_name = '%s' order by create_time desc limit 1" % name)
    return rid if rid.isdigit() else None


def new_rule(token, name, voucher_type, amount, days, trigger):
    ai.clear_limits()
    res = ops.api("POST", "/portal/voucherRule", {"ruleName": name, "voucherType": voucher_type, "amount": amount, "validDays": days,
                                                 "scopeNote": "E2E 测试", "triggerEvent": trigger, "remark": MARK}, token=token)
    return res, rule_id(name)


def set_rule(token, rid, status):
    ai.clear_limits()
    return ops.api("PUT", "/portal/voucherRule/status", {"ruleId": rid, "status": status}, token=token)


def report(token, edition):
    today = time.strftime("%Y-%m-%d")
    res = ops.api("GET", "/portal/voucherReport/list", token=token, params={"startDate": today, "endDate": today, "edition": edition})
    rows = {(r.get("edition"), r.get("voucherType")): r for r in (res.get("data") or [])}
    return res, rows


def vouchers_of(uid, extra=""):
    out = ai.sql("select voucher_id, voucher_type, rule_id, status, ifnull(quota, 0), ifnull(remain_quota, 0), remain_amount, "
                 "ifnull(void_quota, ''), edition, ifnull(ref_key, ''), ifnull(batch_no, ''), 'end' from portal_voucher where user_id = %s %s "
                 "order by create_time" % (uid, extra))
    rows = []
    for line in out.split("\n"):
        if line:
            p = line.split("\t")
            rows.append({"id": p[0], "type": p[1], "rule": p[2], "status": p[3], "quota": int(p[4]), "remain": int(p[5]),
                         "remainAmount": dec(p[6]), "void": p[7], "edition": p[8], "ref": p[9], "batch": p[10]})
    return rows


def batch_issue(token, rid, phones, edition="ai", remark=MARK):
    """按名单预览并确认，等发完；返回 (预览结果, 批次号, 批次状态)"""
    ai.clear_limits()
    res = ops.api("POST", "/portal/voucherBatch/preview", {"ruleId": rid, "targetType": "phones", "phones": phones,
                                                          "edition": edition, "remark": remark}, token=token)
    if not ok(res):
        return res, None, None
    preview = res["data"]
    ai.clear_limits()
    res2 = ops.api("POST", "/portal/voucherBatch/confirm", {"token": preview["token"]}, token=token)
    batch_no = res2.get("data") if ok(res2) else None
    status = None
    for _ in range(30):
        status = ai.sql("select concat(status, '/', issued_count, '/', failed_count) from portal_voucher_batch where batch_no = '%s'" % batch_no)
        if status and not status.startswith("0/"):
            break
        time.sleep(1)
    return dict(res, preview=preview, confirm=res2), batch_no, status


def page_scripts(html):
    """控制台页面是 SPA：HTML 只有壳，钱包文案在壳引用的脚本里。"""
    texts = [html]
    for part in html.split('src="')[1:]:
        src = part.split('"')[0]
        if not src.endswith(".js"):
            continue
        url = src if src.startswith("http") else NEWAPI + (src if src.startswith("/") else "/" + src)
        with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "wallet-e2e"}), timeout=60) as resp:
            texts.append(resp.read().decode("utf-8", "replace"))
    return texts


def admin_site(site):
    """后台接口只在运营后台的 nginx 上（门户域名只转发用户接口，运营后台的公网入口有网关门禁）：
    测试在服务器上直接连运营后台容器（内网），登录令牌和门户域名上拿到的通用"""
    container = {"ai": "aiupopc-platform-platform-admin-1", "park": "aiupopc-web-1", "edu": "aiupopc-campus-campus-admin-1"}[site.name]
    ip = subprocess.run(["docker", "inspect", "-f", "{{range .NetworkSettings.Networks}}{{.IPAddress}} {{end}}", container],
                        capture_output=True, text=True).stdout.split()[0]
    admin = Site(site.name)
    admin.api_base = "http://%s/prod-api" % ip
    return admin


def main():
    global ops, park_ops, edu_ops
    ops, park_ops, edu_ops = admin_site(ai), admin_site(park), admin_site(edu)
    print("[钱包与券补 2A] 平台 %s，园区 %s，校园 %s" % (ai.host, park.host, edu.host))

    print("— 测试账号与临时角色")
    reg, ai_token = ai.register_and_login(PHONE_A, PASSWORD)
    check("A 在 AI 平台注册登录", bool(ai_token), reg.get("msg"))
    if not ai_token:
        return
    uid_a = ai.user_id(PHONE_A)
    n = grant(ai, uid_a, PLATFORM_PERMS)
    check("平台临时角色（%d 项权限）" % n, n >= 15, n)
    ai_token = login(ai, PHONE_A, PASSWORD)
    res, park_token = central_login(ai, ai_token, park)
    check("A 统一登录到园区版", bool(park_token), res.get("msg"))
    park_uid_a = park.user_id(PHONE_A)
    grant(park, park_uid_a, ["portal:opcApply:list", "portal:opcApply:query", "portal:opcApply:audit"])
    res, park_token = central_login(ai, ai_token, park)

    reg, ai_token_b = ai.register_and_login(PHONE_B, PASSWORD)
    uid_b = ai.user_id(PHONE_B)
    res, edu_token = central_login(ai, ai_token_b, edu)
    check("B 统一登录到校园版", bool(edu_token), res.get("msg"))
    edu_uid_b = edu.user_id(PHONE_B)
    grant(edu, edu_uid_b, ["portal:studentAuth:list", "portal:studentAuth:query", "portal:studentAuth:audit"])
    res, edu_token = central_login(ai, ai_token_b, edu)

    # 统一认证登录记下了「进入过哪个门户」
    check("平台记下 A 进入过园区版", ai.sql("select count(*) from portal_user_site where user_id = %s and site = 'park'" % uid_a) == "1")

    _, base_park = report(ai_token, "park")
    _, base_edu = report(ai_token, "edu")
    _, base_ai = report(ai_token, "ai")

    print("— ① 审核通过自动发券（临时规则，测试完关闭）")
    res, rule_settle = new_rule(ai_token, MARK + " 入驻模型券", "1", 0.05, 30, "park_settle")
    check("新建券种默认不自动发放", ok(res) and ai.sql("select status from portal_voucher_rule where rule_id = %s" % rule_settle) == "1", res.get("msg"))
    res, rule_student = new_rule(ai_token, MARK + " 学生券", "1", 0.03, 30, "edu_student")
    zero_name = MARK + " 零面值"
    res, rule_zero = new_rule(ai_token, zero_name, "1", 0, 30, "park_settle")
    res = set_rule(ai_token, rule_zero, "0")
    check("面值为 0 不能开启自动发放", not ok(res), res.get("msg"))
    seeded = ai.sql("select concat(rule_name, ':', status, ':', amount) from portal_voucher_rule where rule_id in "
                    "(1779300000000000001, 1779300000000000002) order by rule_id")
    on = [x for x in seeded.split("\n") if x and x.split(":")[1] == "0"]
    # 默认两个券种都关着；以后运营开了真实规则，测试账号也会领到（结束时一起删掉），这里只提示不算失败
    print("  · 默认券种：%s" % ("都没开自动发放" if not on else "已开启 " + "、".join(on)))

    newapi_a = None
    park.clear_limits()
    res = park.api("POST", "/portal/user/opcApply", {"applicantName": "E2E 测试", "contactPhone": PHONE_A, "entityType": "1",
                                                      "industry": "1", "settleType": "2", "teamSize": 1, "projectName": MARK + " 入驻项目",
                                                      "projectIntro": "E2E 自动化测试，请忽略"}, token=park_token)
    check("A 提交入驻申请", ok(res), res.get("msg"))
    apply_a = park.sql("select apply_id from portal_opc_apply where create_by = %s order by create_time desc limit 1" % park_uid_a)
    time.sleep(1)
    summary = ai.sql("select concat(status, '/', ifnull(platform_user_id, ''), '/', title) from portal_apply_summary "
                     "where source = 'park' and apply_kind = 'settle' and ext_apply_id = %s" % (apply_a or 0))
    check("提交后摘要已推到平台申请中心（待审核、带平台用户）", summary == "0/%s/%s 入驻项目" % (uid_a, MARK), summary)

    res = set_rule(ai_token, rule_settle, "0")
    res2 = set_rule(ai_token, rule_student, "0")
    check("临时开启两条自动发放规则", ok(res) and ok(res2), (res.get("msg"), res2.get("msg")))
    try:
        account = ai.api("GET", "/portal/user/token", token=ai_token).get("data") or {}
        newapi_a = ai.sql("select newapi_user_id from portal_newapi_account where user_id = %s" % uid_a)
        quota_before, _ = newapi_user(newapi_a)
        park.clear_limits()
        res = park_ops.api("PUT", "/portal/opcApply/audit", {"applyId": apply_a, "status": "1", "auditRemark": "E2E 审核通过"}, token=park_token)
        check("园区后台审核通过，说明里带自动发券结果", ok(res) and "已自动发放" in (res.get("msg") or ""), res.get("msg"))

        reg_c, ai_token_c = ai.register_and_login(PHONE_C, PASSWORD)
        res_c, park_token_c = central_login(ai, ai_token_c, park)

        edu.clear_limits()
        res = edu.api("POST", "/portal/user/studentAuth", {"realName": "E2E 测试", "school": MARK + " 大学", "college": "测试学院",
                                                            "degree": "2", "entryYear": 2024, "chsiCode": "E2E" + secrets.token_hex(6).upper(),
                                                            "contactPhone": PHONE_B, "track": "1"}, token=edu_token)
        check("B 提交学生认证", ok(res), res.get("msg"))
        auth_b = edu.sql("select auth_id from portal_student_auth where create_by = %s order by create_time desc limit 1" % edu_uid_b)
        edu.clear_limits()
        res = edu_ops.api("PUT", "/portal/studentAuth/audit", {"authId": auth_b, "status": "1", "auditRemark": "E2E 认证通过"}, token=edu_token)
        check("校园后台认证通过，说明里带自动发券结果", ok(res) and "已自动发放" in (res.get("msg") or ""), res.get("msg"))
    finally:
        res = set_rule(ai_token, rule_settle, "1")
        res2 = set_rule(ai_token, rule_student, "1")
        check("测试完两条规则恢复关闭", ok(res) and ok(res2)
              and ai.sql("select count(*) from portal_voucher_rule where rule_id in (%s, %s) and status = '0'" % (rule_settle, rule_student)) == "0")

    va = [v for v in vouchers_of(uid_a) if v["rule"] == rule_settle]
    want_q = quota_of(0.05)
    check("A 收到一张入驻模型券（额度、来源、记入园区版）",
          len(va) == 1 and va[0]["quota"] == want_q and va[0]["ref"] == "park:settle:%s" % apply_a and va[0]["edition"] == "park",
          va)
    quota_after, _ = newapi_user(newapi_a)
    issued_q = sum(v["quota"] for v in vouchers_of(uid_a) if v["ref"] == "park:settle:%s" % apply_a)
    check("A 的 Token 余额增加了券面值", quota_after - quota_before == issued_q and issued_q >= want_q,
          "%d → %d" % (quota_before, quota_after))
    check("发券流水", ai.sql("select count(*) from portal_voucher_log where user_id = %s and event_type = 'issue' and voucher_id = %s"
                         % (uid_a, va[0]["id"] if va else 0)) == "1")
    note = ai.sql("select ifnull(voucher_note, '') from portal_apply_summary where source = 'park' and ext_apply_id = %s" % apply_a)
    check("申请中心记下发券结果", note.startswith("已自动发放"), note)
    vb = [v for v in vouchers_of(uid_b) if v["rule"] == rule_student]
    check("B 收到一张学生认证券（记入校园版）", len(vb) == 1 and vb[0]["quota"] == quota_of(0.03) and vb[0]["edition"] == "edu", vb)
    quota_flag = edu.sql("select concat(quota_status, '/', left(ifnull(quota_remark, ''), 5)) from portal_student_auth where auth_id = %s" % auth_b)
    check("学生认证的额度发放状态记为已发放", quota_flag.startswith("1/已自动发放"), quota_flag)

    # 补推：把 A 的申请标成「未推送」，C 提交一份申请时会顺带补推它。规则按「审核前就开着」重新打开（开启时间往前挪），
    # 平台会再按规则发一次，同一条规则对同一份申请只发一次（唯一键），不会多发
    park.sql("update portal_opc_apply set platform_sync = '0' where apply_id = %s" % apply_a)
    ai.sql("update portal_voucher_rule set status = '0', enable_time = date_sub(now(), interval 1 hour) where rule_id = %s" % rule_settle)
    try:
        park.clear_limits()
        res = park.api("POST", "/portal/user/opcApply", {"applicantName": "E2E 测试 C", "contactPhone": PHONE_C, "entityType": "1",
                                                          "industry": "1", "settleType": "2", "teamSize": 1, "projectName": MARK + " 第二个项目",
                                                          "projectIntro": "E2E 自动化测试，请忽略"}, token=park_token_c)
        time.sleep(1)
    finally:
        set_rule(ai_token, rule_settle, "1")
    synced = park.sql("select platform_sync from portal_opc_apply where apply_id = %s" % apply_a)
    again = [v for v in vouchers_of(uid_a) if v["rule"] == rule_settle]
    check("补推了「未推送」的申请，且没有重复发券", ok(res) and synced == "1" and len(again) == 1, "%s / %d 张" % (synced, len(again)))

    print("— ② 批量发放")
    res, rule_batch = new_rule(ai_token, MARK + " 批量券", "1", 0.02, 7, "none")
    out, batch1, status = batch_issue(ai_token, rule_batch, "%s\n13800000099\nabc,%s" % (PHONE_A, PHONE_A))
    pv = out.get("preview") or {}
    check("预览：去重后 1 人、总金额 0.02 元", pv.get("count") == 1 and dec(pv.get("totalAmount")) == Decimal("0.02"), pv.get("count"))
    check("预览：没注册的手机号单列", "13800000099" in (pv.get("unmatched") or []), pv.get("unmatched"))
    check("预览：格式不对的单列", "abc" in (pv.get("invalid") or []), pv.get("invalid"))
    check("预览样例里手机号打码", all("****" in (s.get("phone") or "****") for s in pv.get("sample") or []), pv.get("sample"))
    check("确认后在后台发完（1/1，无失败）", status == "1/1/0", status)
    ai.clear_limits()
    res = ops.api("POST", "/portal/voucherBatch/confirm", {"token": pv.get("token")}, token=ai_token)
    check("同一份预览不能再确认", not ok(res), res.get("msg"))
    vbatch = [v for v in vouchers_of(uid_a) if v["batch"] == batch1]
    check("批量券到账（记入 AI 平台）", len(vbatch) == 1 and vbatch[0]["edition"] == "ai" and vbatch[0]["quota"] == quota_of(0.02), vbatch)
    ai.clear_limits()
    res = ops.api("POST", "/portal/voucherBatch/preview", {"ruleId": rule_batch, "targetType": "edition", "targetEdition": "park",
                                                          "verifiedOnly": True}, token=ai_token)
    ids = [str(s.get("userId")) for s in ((res.get("data") or {}).get("sample") or [])]
    check("按版本预览：园区版已入驻的用户里有 A（只预览，不发）", ok(res) and str(uid_a) in ids, (res.get("msg"), (res.get("data") or {}).get("count")))
    ai.clear_limits()
    res = ops.api("POST", "/portal/voucherBatch/preview", {"ruleId": rule_zero, "targetType": "phones", "phones": PHONE_A}, token=ai_token)
    check("面值为 0 的券种不能批量发", not ok(res), res.get("msg"))
    res = ops.api("GET", "/portal/voucherBatch/list", token=ai_token, params={"pageNum": 1, "pageSize": 10})
    check("发放记录里有这个批次", ok(res) and any(r.get("batchNo") == batch1 for r in res["data"]["rows"]))

    print("— ③ 先扣券、后扣余额")
    ai.sql("insert into portal_redeem_code (code_id, code, batch_no, batch_name, amount, status, create_time) "
           "values (%d, '%s', '%s', 'E2E 钱包测试', 0.10, '0', now())" % (REDEEM_ID, REDEEM_CODE, MARK))
    ai.clear_limits()
    res = ai.api("POST", "/portal/user/redeem", {"code": REDEEM_CODE}, token=ai_token)
    check("A 用兑换码充 0.10 元（兑换码在 AI 平台用）", ok(res), res.get("msg"))
    res = ai.api("GET", "/portal/user/wallet", token=ai_token)
    wallet = res.get("data") or {}
    model_vs = [v for v in vouchers_of(uid_a) if v["type"] == "1" and v["status"] == "0"]
    remain0 = sum(v["remain"] for v in model_vs)
    quota0, used0 = newapi_user(newapi_a)
    check("钱包：两张模型券、券余额 0.07 元", ok(res) and len(model_vs) == 2 and dec(wallet.get("modelVoucherRemain")) == Decimal("0.07"),
          wallet.get("modelVoucherRemain"))
    paid0 = quota0 - remain0
    check("余额 = 券剩余 + 兑换码余额", abs(yuan_of(paid0) - Decimal("0.10")) <= Decimal("0.0002"), "%s 元" % yuan_of(paid0))

    batch_v = next(v for v in model_vs if v["batch"] == batch1)
    settle_v = next(v for v in model_vs if v["rule"] == rule_settle)
    use = batch_v["remain"] + 1000
    newapi_sql("update users set quota = quota - %d, used_quota = used_quota + %d where id = %s" % (use, use, newapi_a))
    res = ai.api("GET", "/portal/user/wallet", token=ai_token)
    after = {v["id"]: v for v in vouchers_of(uid_a)}
    check("先扣快到期的批量券（7 天）：用完", after[batch_v["id"]]["remain"] == 0 and after[batch_v["id"]]["status"] == "1", after[batch_v["id"]])
    check("再扣入驻券（30 天）：少了 1000 额度", after[settle_v["id"]]["remain"] == settle_v["remain"] - 1000, after[settle_v["id"]]["remain"])
    quota1, used1 = newapi_user(newapi_a)
    remain1 = after[batch_v["id"]]["remain"] + after[settle_v["id"]]["remain"]
    check("兑换码余额没动：余额 − 券剩余 仍是 0.10 元", quota1 - remain1 == paid0, "%d / %d" % (quota1 - remain1, paid0))
    used_log = ai.sql("select ifnull(sum(quota), 0) from portal_voucher_log where user_id = %s and event_type = 'use'" % uid_a)
    check("使用流水合计 = 新增用量", used_log == str(use), "%s / %d" % (used_log, use))
    wallet = res.get("data") or {}
    check("钱包余额与 Token 超市一致", dec(wallet.get("balance")) == yuan_of(quota1).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP),
          "%s / %s" % (wallet.get("balance"), yuan_of(quota1)))

    print("— ④ 到期作废")
    remain_settle = after[settle_v["id"]]["remain"]
    ai.sql("update portal_voucher set expire_time = date_sub(now(), interval 1 minute) where voucher_id = %s" % settle_v["id"])
    ai.clear_limits()
    res = ops.api("POST", "/portal/voucher/expire/run", token=ai_token)
    check("手动执行到期处理", ok(res) and (res.get("data") or {}).get("expired", 0) >= 1, res.get("data"))
    v = {x["id"]: x for x in vouchers_of(uid_a)}[settle_v["id"]]
    quota2, _ = newapi_user(newapi_a)
    check("到期的入驻券作废，回收它的剩余（余额够）", v["status"] == "2" and v["void"] == str(remain_settle), v)
    check("Token 余额减少了回收的额度", quota1 - quota2 == remain_settle, "%d → %d" % (quota1, quota2))

    # 余额不够的情况：再发一张批量券，把余额改得比券剩余少（模拟余额被别处扣掉），到期只回收余额那么多
    out, batch2, status = batch_issue(ai_token, rule_batch, PHONE_A)
    v2 = next(x for x in vouchers_of(uid_a) if x["batch"] == batch2)
    newapi_sql("update users set quota = 300 where id = %s" % newapi_a)
    ai.sql("update portal_voucher set expire_time = date_sub(now(), interval 1 minute) where voucher_id = %s" % v2["id"])
    ai.clear_limits()
    ops.api("POST", "/portal/voucher/expire/run", token=ai_token)
    v2 = {x["id"]: x for x in vouchers_of(uid_a)}[v2["id"]]
    quota3, _ = newapi_user(newapi_a)
    remark = ai.sql("select ifnull(remark, '') from portal_voucher where voucher_id = %s" % v2["id"])
    check("余额不足时回收 = min(券剩余, 余额) = 300", v2["status"] == "2" and v2["void"] == "300" and quota3 == 0, (v2["void"], quota3))
    check("券上写明只回收了多少", "余额不足" in remark, remark)

    # 报表的增量要和测试账号的流水对得上（金额都按流水里记的元算）
    test_ids = ",".join(str(x) for x in (uid_a, uid_b))

    def flow(edition, events):
        return dec(ai.sql("select ifnull(sum(amount), 0) from portal_voucher_log where user_id in (%s) and edition = '%s' "
                          "and voucher_type = '1' and event_type in (%s)" % (test_ids, edition, events)))

    def delta(rows, base, edition, key):
        return dec((rows.get((edition, "1")) or {}).get(key)) - dec((base.get((edition, "1")) or {}).get(key))

    res, rows_park = report(ai_token, "park")
    _, rows_edu = report(ai_token, "edu")
    _, rows_ai = report(ai_token, "ai")
    check("券补报表·园区版：发放、作废的增量与流水一致（作废 = 回收额）",
          delta(rows_park, base_park, "park", "issueAmount") == flow("park", "'issue'")
          and delta(rows_park, base_park, "park", "voidAmount") == yuan_of(remain_settle) == flow("park", "'void'"),
          (delta(rows_park, base_park, "park", "issueAmount"), delta(rows_park, base_park, "park", "voidAmount")))
    check("券补报表·校园版：发放 +0.03", delta(rows_edu, base_edu, "edu", "issueAmount") == Decimal("0.03") == flow("edu", "'issue'"),
          delta(rows_edu, base_edu, "edu", "issueAmount"))
    check("券补报表·AI 平台：发放 +0.04、使用与流水一致、作废 = 300 额度",
          delta(rows_ai, base_ai, "ai", "issueAmount") == Decimal("0.04")
          and delta(rows_ai, base_ai, "ai", "useAmount") == flow("ai", "'use', 'deduct'") > 0
          and delta(rows_ai, base_ai, "ai", "voidAmount") == yuan_of(300),
          (delta(rows_ai, base_ai, "ai", "issueAmount"), delta(rows_ai, base_ai, "ai", "useAmount"),
           delta(rows_ai, base_ai, "ai", "voidAmount")))
    total = next((r for r in res.get("data") or [] if r.get("edition") == "all"), None)
    check("报表最后一行是合计", total is not None and total.get("editionLabel") == "合计", total and total.get("editionLabel"))

    print("— ⑤ 算力券审批抵扣")
    res, rule_compute = new_rule(ai_token, MARK + " 算力券", "2", 1.00, 30, "none")
    out, batch3, status = batch_issue(ai_token, rule_compute, PHONE_A)
    quota_c_before, _ = newapi_user(newapi_a)
    cv = next((x for x in vouchers_of(uid_a) if x["batch"] == batch3), None)
    check("算力券到账（不进 Token 余额）", cv is not None and cv["type"] == "2" and cv["remainAmount"] == Decimal("1.0000")
          and newapi_user(newapi_a)[0] == quota_c_before, cv)
    computes = ai.api("GET", "/portal/open/compute/list").get("data") or []
    compute_id = str(computes[0]["computeId"]) if computes else None
    body = {"computeId": compute_id, "companyName": MARK + " 算力单位", "contactName": "测试", "contactPhone": PHONE_A,
            "quantity": 1, "durationMonths": 1, "purpose": "E2E 自动化测试，请忽略"}
    ai.clear_limits()
    res = ai.api("POST", "/portal/user/computeApply", body, token=ai_token)
    apply1 = ai.sql("select apply_id from portal_compute_apply where company_name = '%s 算力单位' order by create_time desc limit 1" % MARK)
    check("A 在平台提交算力申请（记下平台用户）", ok(res) and ai.sql("select platform_user_id from portal_compute_apply where apply_id = %s" % apply1) == str(uid_a),
          res.get("msg"))
    res = ops.api("GET", "/portal/computeApply/%s/vouchers" % apply1, token=ai_token)
    check("审核时能看到申请人的算力券", ok(res) and any(str(x.get("voucherId")) == cv["id"] for x in res.get("data") or []), res.get("data"))
    ai.clear_limits()
    res = ops.api("PUT", "/portal/computeApply/audit", {"applyId": apply1, "status": "1", "auditRemark": "E2E 通过，用券抵扣",
                                                        "voucherAmount": 0.6}, token=ai_token)
    got = ai.sql("select concat(status, '/', ifnull(voucher_amount, '')) from portal_compute_apply where apply_id = %s" % apply1)
    cv2 = {x["id"]: x for x in vouchers_of(uid_a)}[cv["id"]]
    check("审核通过并抵扣 0.6 元", ok(res) and got == "1/0.6000", (res.get("msg"), got))
    check("算力券剩余 0.4 元、有抵扣流水", cv2["remainAmount"] == Decimal("0.4000")
          and ai.sql("select concat(amount, '/', ref) from portal_voucher_log where voucher_id = %s and event_type = 'deduct'" % cv["id"])
          == "0.6000/compute:%s" % apply1, cv2)
    ai.clear_limits()
    res = ai.api("POST", "/portal/user/computeApply", body, token=ai_token)
    apply2 = ai.sql("select apply_id from portal_compute_apply where company_name = '%s 算力单位' and status = '0' order by create_time desc limit 1" % MARK)
    ai.clear_limits()
    res = ops.api("PUT", "/portal/computeApply/audit", {"applyId": apply2, "status": "1", "voucherAmount": 5}, token=ai_token)
    still = ai.sql("select status from portal_compute_apply where apply_id = %s" % apply2)
    check("券不够时整笔不审（申请仍待审核）", not ok(res) and still == "0", (res.get("msg"), still))
    ai.clear_limits()
    res = ops.api("PUT", "/portal/computeApply/audit", {"applyId": apply2, "status": "2", "auditRemark": "E2E 驳回"}, token=ai_token)
    park.clear_limits()
    res = park.api("POST", "/portal/user/computeApply", dict(body, companyName=MARK + " 园区算力单位"), token=park_token)
    apply3 = ai.sql("select apply_id from portal_compute_apply where company_name = '%s 园区算力单位' order by create_time desc limit 1" % MARK)
    pu = ai.sql("select concat(ext_source, '/', ifnull(platform_user_id, '')) from portal_compute_apply where apply_id = %s" % (apply3 or 0))
    check("园区版转来的算力申请带上了平台用户", pu == "park/%s" % uid_a, pu)
    res = ops.api("GET", "/portal/computeApply/%s/vouchers" % apply3, token=ai_token)
    check("园区版转来的申请也能用申请人的算力券", ok(res) and any(str(x.get("voucherId")) == cv["id"] for x in res.get("data") or []))

    print("— ⑥ 兑换码只在 AI 平台")
    # 2026-10-28 起 /wallet 由 new-api 原样返回（线上响应头 x-new-api-version: v1.0.0-rc.46）。
    # HTML 是 SPA 壳（div#root + /static/js/*），没有 community-ui 在 </head> 前注入的 /aiupopc-ui/ 样式。
    # 兑换框不在 HTML 里：钱包脚本里 input#redemption-code 只在 topupInfo.enable_redemption !== false 时渲染，
    # 否则显示「管理员确认合规条款之前，兑换码功能不可用。」
    # rc.46 的 enable_redemption = 已确认合规且条款版本为 v1（payment_setting.compliance_confirmed + compliance_terms_version）。
    # 在线充值没开时另有一句「尚未启用在线充值。请使用兑换码或联系管理员。」，那句不代表兑换框被关掉。
    with urllib.request.urlopen(urllib.request.Request(NEWAPI + "/wallet", headers={"User-Agent": "wallet-e2e"}), timeout=30) as resp:
        html = resp.read().decode()
    native_shell = 'id="root"' in html or "id='root'" in html
    skin = "/aiupopc-ui/" in html
    check("控制台钱包页是 new-api 原版页面，没有注入换肤样式", native_shell and not skin,
          "含 /aiupopc-ui/" if skin else ("" if native_shell else "页面里没有 id=root"))
    scripts = page_scripts(html)
    locked_copy = "管理员确认合规条款之前，兑换码功能不可用。"
    topup_copy = "尚未启用在线充值。请使用兑换码或联系管理员。"
    has_locked = any(locked_copy in text for text in scripts)
    has_topup_hint = any(topup_copy in text for text in scripts)
    options = newapi_admin("GET", "/api/option/").get("data") or []
    opt = {o.get("key"): "" if o.get("value") is None else str(o.get("value")) for o in options}
    confirmed = opt.get("payment_setting.compliance_confirmed", "").strip().lower() in ("true", "1", "t")
    terms = opt.get("payment_setting.compliance_terms_version", "").strip()
    redemption_locked = not (confirmed and terms == "v1")
    check("原版钱包在管理员确认合规前不渲染兑换输入",
          redemption_locked and (has_locked or has_topup_hint),
          "compliance_confirmed=%s terms=%s 合规文案=%s 未开在线充值文案=%s" % (
              opt.get("payment_setting.compliance_confirmed", ""), terms, has_locked, has_topup_hint))
    topup = opt.get("TopUpLink", "")
    check("钱包页「需要兑换码？」指向 AI 平台「钱包与券」", topup.endswith("/user?tab=wallet"), topup)

    print("— ⑦ 申请中心与我的申请")
    products = ai.api("GET", "/portal/open/office/list").get("data") or []
    ai.clear_limits()
    res = ai.api("POST", "/portal/user/office/lead", {"productId": str(products[0]["productId"]) if products else None, "leadType": "2",
                                                      "companyName": MARK + " 办公单位", "contactName": "测试", "contactPhone": PHONE_A,
                                                      "seats": 3, "message": "E2E 自动化测试，请忽略"}, token=ai_token)
    check("A 提交 AI 办公咨询", ok(res), res.get("msg"))
    ai.clear_limits()
    res = ai.api("POST", "/portal/user/cooperationApply", {"coopType": "17", "orgName": MARK + " 采购单位", "contactName": "测试",
                                                           "contactPhone": PHONE_A, "content": "E2E 自动化测试，请忽略"}, token=ai_token)
    check("A 提交采购与合作需求", ok(res), res.get("msg"))
    res = ops.api("GET", "/portal/applyCenter/list", token=ai_token, params={"keyword": MARK, "pageNum": 1, "pageSize": 50})
    kinds = {r.get("kind") for r in (res.get("data") or {}).get("rows") or []}
    check("申请中心看得到四类：AI 办公、算力、采购合作、入驻 / 学生认证",
          {"office", "compute", "coop", "settle"} <= kinds and ("student" in kinds), sorted(kinds))
    settle_row = next((r for r in (res.get("data") or {}).get("rows") or [] if r.get("kind") == "settle" and str(r.get("extApplyId")) == str(apply_a)), {})
    check("入驻申请这一行能定位到门户里的申请、带发券结果", (settle_row.get("voucherNote") or "").startswith("已自动发放"), settle_row.get("voucherNote"))
    res = ops.api("GET", "/portal/applyCenter/counts", token=ai_token)
    check("申请中心计数", ok(res) and "settle" in (res.get("data") or {}), res.get("data"))
    res = ai.api("GET", "/portal/user/apply/mine", token=ai_token, params={"pageNum": 1, "pageSize": 50})
    rows = (res.get("data") or {}).get("rows") or []
    mine = {r.get("kind") for r in rows}
    check("我的申请：AI 办公、算力、采购合作、入驻合在一起", {"office", "compute", "coop", "settle"} <= mine, sorted(mine))
    check("我的申请不带 AI 办公的内部跟进记录", all(not r.get("note") for r in rows if r.get("kind") == "office"))
    res = ai.api("GET", "/portal/user/apply/mine", token=ai_token_b, params={"pageNum": 1, "pageSize": 50})
    check("B 的我的申请里有学生认证、没有 A 的申请", ok(res) and {r.get("kind") for r in res["data"]["rows"]} == {"student"},
          [r.get("kind") for r in (res.get("data") or {}).get("rows") or []])
    res = park.api("GET", "/portal/user/wallet", token=park_token)
    check("门户没有钱包接口（钱包在 AI 平台）", not ok(res), res.get("msg"))
    res = ops.api("GET", "/portal/voucher/list", params={"pageNum": 1, "pageSize": 1}, token=ai_token_b)
    check("没有权限的账号看不到券记录", not ok(res), res.get("code"))


def cleanup():
    ids = [x for x in (ai.user_id(p) for p in (PHONE_A, PHONE_B, PHONE_C)) if x]
    if ids:
        id_list = ",".join(ids)
        ai.sql("delete from portal_voucher_log where user_id in (%s)" % id_list)
        ai.sql("delete from portal_voucher where user_id in (%s)" % id_list)
        ai.sql("delete from portal_wallet_account where user_id in (%s)" % id_list)
        ai.sql("delete from portal_user_site where user_id in (%s)" % id_list)
        ai.sql("delete from portal_apply_summary where platform_user_id in (%s)" % id_list)
    ai.sql("delete from portal_voucher_batch where remark = '%s'" % MARK)
    ai.sql("delete from portal_voucher_rule where remark = '%s'" % MARK)
    ai.sql("delete from portal_redeem_code where code_id = %d" % REDEEM_ID)
    ai.sql("delete from portal_compute_apply where company_name like '%s%%'" % MARK)
    ai.sql("delete from portal_office_lead where company_name like '%s%%'" % MARK)
    ai.sql("delete from portal_cooperation_apply where org_name like '%s%%'" % MARK)
    for site, phone_list in ((park, (PHONE_A, PHONE_C)), (edu, (PHONE_B,))):
        for phone in phone_list:
            uid = site.user_id(phone)
            if uid:
                site.sql("delete from portal_opc_apply where create_by = %s" % uid)
                if site is edu:
                    site.sql("delete from portal_student_auth where create_by = %s" % uid)
    ai.sql("delete from portal_apply_summary where title like '%s%%'" % MARK)
    for site in (ai, park, edu):
        revoke(site)
    for phone in (PHONE_A, PHONE_B, PHONE_C):
        cleanup_phone(phone)


if __name__ == "__main__":
    cleanup()
    try:
        main()
    finally:
        cleanup()
        left = ai.sql("select count(*) from portal_voucher_rule where remark = '%s'" % MARK)
        print("  清理：临时券种剩 %s 条，测试账号 %s 个" % (left, sum(1 for p in (PHONE_A, PHONE_B, PHONE_C) if ai.user_id(p))))
    print("\n%d/%d 通过" % (sum(results), len(results)))
    sys.exit(0 if all(results) else 1)

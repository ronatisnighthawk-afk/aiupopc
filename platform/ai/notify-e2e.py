#!/usr/bin/env python3
"""消息通知（路线图第二步 2B 前半：站内消息 + 通知短信）端到端测试（在服务器上跑）。

用法：python3 /opt/aiupopc-platform/notify-e2e.py
测试账号走统一认证（在 AI 平台注册，用平台票据登录到门户）：
  13800000021  园区版入驻、平台和园区的算力申请、AI 办公咨询、采购合作、券到账 / 快到期 / 到期作废
  13800000022  校园版学生认证（驳回）
从不发真实短信：测试号码（138000000 开头）在真实发送模式下也会被拦下，记为「测试号码不发」；短信模板号没配时记为「空跑」。
测试里任何一条发送记录变成「已提交」都算失败。后台操作用临时角色（只给测试账号）；券用算力券（不进 Token 余额、不开 Token 账号）。
结束时删除测试账号、消息、短信记录、申请、券、临时券种和角色。
覆盖：
  ① 门户推来的审核结果：园区入驻通过 → 站内消息 + 短信记录（通过模板，变量「入驻申请」）；同一次审核重推不重复；改判驳回再通知一次
  ② 校园学生认证驳回 → 站内消息 + 短信记录（未通过模板，变量「学生认证」）
  ③ 算力申请：平台通过 / 驳回、园区转来的通过，都通知申请人（短信变量「算力申请」）
  ④ AI 办公咨询改状态、采购合作处理：只发站内消息；只追加跟进说明（状态没变）不通知，跟进记录不进消息
  ⑤ 券：批量发券到账、7 天内到期提醒（每张只提醒一次）、到期作废，都只发站内消息
  ⑥ 我的消息：列表、只看未读、按类别、未读数、标已读（不能标别人的）、全部已读
  ⑦ 门户铃铛：园区、校园的未读数与平台一致；门户不提供消息列表（门户后端还没部署 2B 时标为「等门户发版」，不算失败）
  ⑧ 运营后台：消息、短信记录、短信模式；发测试短信（测试号码不发）；没有权限的看不到
"""
import json
import secrets
import subprocess
import sys
import time
import urllib.error
import urllib.request

import e2e_common
from e2e_common import Site, central_login, cleanup_phone, env_value

PHONE_A, PHONE_B = "13800000021", "13800000022"
PASSWORD = "Test@" + secrets.token_hex(4)
MARK = "E2E-2B"
ROLE_ID = 1779900000000000002
SMS_DONE = ("2", "5")  # 空跑 / 测试号码不发
PLATFORM_PERMS = ["portal:notify:list", "portal:notify:query", "portal:notify:test",
                  "portal:computeApply:list", "portal:computeApply:query", "portal:computeApply:audit",
                  "portal:officeLead:list", "portal:officeLead:query", "portal:officeLead:follow",
                  "portal:cooperationApply:list", "portal:cooperationApply:query", "portal:cooperationApply:audit",
                  "portal:voucherRule:list", "portal:voucherRule:query", "portal:voucherRule:add", "portal:voucherRule:edit",
                  "portal:voucherBatch:list", "portal:voucherBatch:query", "portal:voucherBatch:add",
                  "portal:voucher:list", "portal:voucher:query", "portal:voucher:expire"]

results = []
waiting = []  # 只针对门户新界面、门户还没发版所以没测的项
ai, park, edu = Site("ai"), Site("park"), Site("edu")
ops = park_ops = edu_ops = None


def check(name, cond, detail=""):
    results.append(bool(cond))
    print("  %s %s%s" % ("✓" if cond else "✗", name, ("  (" + str(detail)[:240] + ")") if detail != "" else ""))
    return cond


def ok(res):
    return isinstance(res, dict) and res.get("code") == 200


def login(site, phone, password):
    """密码登录（重新登录后临时角色的权限才生效）"""
    site.clear_limits()
    uuid, answer = site.captcha()
    res = site.api("POST", "/auth/login", {"username": phone, "password": password, "code": answer, "uuid": uuid,
                                           "clientId": e2e_common.CLIENT_ID, "grantType": "password"}, encrypt=True)
    return (res.get("data") or {}).get("access_token")


def grant(site, user_id, perms):
    site.sql("insert ignore into sys_role (role_id, role_name, role_key, role_sort, data_scope, status, del_flag, create_time, remark) "
             "values (%d, 'E2E 通知测试', 'e2e_notify', 99, '5', '0', '0', now(), 'notify-e2e 临时角色，测试结束删除')" % ROLE_ID)
    site.sql("insert ignore into sys_role_menu (role_id, menu_id) select %d, menu_id from sys_menu where perms in (%s)"
             % (ROLE_ID, ",".join("'%s'" % p for p in perms)))
    site.sql("insert ignore into sys_user_role (user_id, role_id) values (%s, %d)" % (user_id, ROLE_ID))
    return int(site.sql("select count(*) from sys_role_menu where role_id = %d" % ROLE_ID) or 0)


def revoke(site):
    site.sql("delete from sys_user_role where role_id = %d" % ROLE_ID)
    site.sql("delete from sys_role_menu where role_id = %d" % ROLE_ID)
    site.sql("delete from sys_role where role_id = %d" % ROLE_ID)


def container_ip(name):
    out = subprocess.run(["docker", "inspect", "-f", "{{range .NetworkSettings.Networks}}{{.IPAddress}} {{end}}", name],
                         capture_output=True, text=True).stdout.split()
    return out[0] if out else None


def admin_site(site):
    """后台接口只在运营后台的 nginx 上：测试在服务器上直接连运营后台容器（内网），登录令牌通用"""
    container = {"ai": "aiupopc-platform-platform-admin-1", "park": "aiupopc-web-1", "edu": "aiupopc-campus-campus-admin-1"}[site.name]
    admin = Site(site.name)
    admin.api_base = "http://%s/prod-api" % container_ip(container)
    return admin


def internal_sync(body):
    """以园区版的身份调平台内部接口推一份申请摘要（与门户后端推送的一样）"""
    url = "http://%s:8080/portal/internal/apply/sync" % container_ip("aiupopc-platform-platform-server-1")
    req = urllib.request.Request(url, method="POST", data=json.dumps(body, ensure_ascii=False).encode(),
                                 headers={"Content-Type": "application/json", "X-Platform-Client": "park",
                                          "X-Platform-Secret": env_value("/opt/aiupopc-platform/secrets.env", "PLATFORM_PARK_SECRET")})
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            return json.loads(resp.read().decode())
    except urllib.error.HTTPError as e:
        return {"code": e.code, "msg": str(e)}


def messages_of(uid, extra=""):
    out = ai.sql("select message_id, event, category, read_flag, title, ifnull(content, ''), ref_key, 'end' from portal_message "
                 "where user_id = %s %s order by create_time, message_id" % (uid, extra))
    rows = []
    for line in out.split("\n"):
        if line:
            p = line.split("\t")
            rows.append({"id": p[0], "event": p[1], "category": p[2], "read": p[3], "title": p[4], "content": p[5], "ref": p[6]})
    return rows


def sms_of(message_id, wait=True):
    """一条消息的短信记录；发送是在事务提交后异步做的，等它离开「待发送」"""
    row = ""
    for _ in range(20):
        row = ai.sql("select concat_ws('|', status, template_key, ifnull(params, ''), ifnull(template_id, ''), ifnull(biz_id, ''), "
                     "ifnull(phone, '')) from portal_sms_log where message_id = %s" % message_id)
        if not wait or (row and not row.startswith("0|")):
            break
        time.sleep(0.5)
    if not row:
        return None
    p = row.split("|")
    return {"status": p[0], "template": p[1], "params": json.loads(p[2] or "{}"), "templateId": p[3], "bizId": p[4], "phone": p[5]}


def sms_ok(sms, template, apply_name, phone):
    return (sms is not None and sms["status"] in SMS_DONE and sms["template"] == template and sms["params"] == {"apply": apply_name}
            and sms["templateId"] == "" and sms["bizId"] == "" and sms["phone"] == phone)


def last_message(uid, event, ref_like):
    rows = messages_of(uid, "and event = '%s' and ref_key like '%s'" % (event, ref_like))
    return rows[-1] if rows else None


def main():
    global ops, park_ops, edu_ops
    ops, park_ops, edu_ops = admin_site(ai), admin_site(park), admin_site(edu)
    print("[消息通知 2B] 平台 %s，园区 %s，校园 %s" % (ai.host, park.host, edu.host))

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
    grant(park, park.user_id(PHONE_A), ["portal:opcApply:list", "portal:opcApply:query", "portal:opcApply:audit"])
    res, park_token = central_login(ai, ai_token, park)

    reg, ai_token_b = ai.register_and_login(PHONE_B, PASSWORD)
    uid_b = ai.user_id(PHONE_B)
    res, edu_token = central_login(ai, ai_token_b, edu)
    check("B 统一登录到校园版", bool(edu_token), res.get("msg"))
    grant(edu, edu.user_id(PHONE_B), ["portal:studentAuth:list", "portal:studentAuth:query", "portal:studentAuth:audit"])
    res, edu_token = central_login(ai, ai_token_b, edu)

    res = ops.api("GET", "/portal/notify/sms/config", token=ai_token)
    cfg = res.get("data") or {}
    check("短信模式接口：发短信的是入驻、学生认证、算力三类审核结果", ok(res) and cfg.get("kinds") == ["compute", "settle", "student"], cfg)
    check("测试号码前缀包含 138000000", "138000000" in (cfg.get("testPrefixes") or []), cfg.get("testPrefixes"))
    print("  · 当前短信模式：%s" % ("空跑（只记录）" if cfg.get("dryRun") else "真实发送（测试号码仍不发）"))

    print("— ① 园区入驻审核结果")
    park.clear_limits()
    res = park.api("POST", "/portal/user/opcApply", {"applicantName": "E2E 测试", "contactPhone": PHONE_A, "entityType": "1",
                                                      "industry": "1", "settleType": "2", "teamSize": 1, "projectName": MARK + " 入驻项目",
                                                      "projectIntro": "E2E 自动化测试，请忽略"}, token=park_token)
    check("A 在园区提交入驻申请", ok(res), res.get("msg"))
    apply_a = park.sql("select apply_id from portal_opc_apply where create_by = %s order by create_time desc limit 1" % park.user_id(PHONE_A))
    time.sleep(1)
    check("提交（待审核）不通知", not messages_of(uid_a, "and ref_key like 'apply:park:settle:%s:%%'" % apply_a))
    park.clear_limits()
    res = park_ops.api("PUT", "/portal/opcApply/audit", {"applyId": apply_a, "status": "1", "auditRemark": "E2E 审核通过"}, token=park_token)
    check("园区后台审核通过", ok(res), res.get("msg"))
    time.sleep(1)
    m = last_message(uid_a, "apply_result", "apply:park:settle:%s:1:%%" % apply_a)
    check("A 收到「入驻申请已通过」（带项目名和审核意见）", m and m["title"] == "入驻申请已通过" and MARK + " 入驻项目" in m["content"]
          and "E2E 审核通过" in m["content"] and m["category"] == "apply", m)
    sms = sms_of(m["id"]) if m else None
    check("同时记了一条短信：通过模板、变量「入驻申请」、发到 A 的手机号、没有真发", sms_ok(sms, "approved", "入驻申请", PHONE_A), sms)

    summary = ai.sql("select concat_ws('|', ext_user_id, ifnull(submit_time, ''), ifnull(audit_time, ''), title) from portal_apply_summary "
                     "where source = 'park' and apply_kind = 'settle' and ext_apply_id = %s" % apply_a).split("|")
    body = {"kind": "settle", "extApplyId": int(apply_a), "extUserId": int(summary[0]), "platformUserId": int(uid_a), "title": summary[3],
            "applicant": "E2E 测试", "contactPhone": PHONE_A, "status": "1", "auditRemark": "E2E 审核通过",
            "submitTime": summary[1], "auditTime": summary[2]}
    res = internal_sync(body)
    time.sleep(1)
    check("同一次审核重推：不重复通知", ok(res) and len(messages_of(uid_a, "and ref_key like 'apply:park:settle:%s:%%'" % apply_a)) == 1, res.get("msg"))
    res = internal_sync(dict(body, status="2", auditRemark="E2E 改判驳回", auditTime=time.strftime("%Y-%m-%d %H:%M:%S")))
    time.sleep(1)
    m2 = last_message(uid_a, "apply_result", "apply:park:settle:%s:2:%%" % apply_a)
    check("改判驳回：再通知一次「入驻申请未通过」", ok(res) and m2 and m2["title"] == "入驻申请未通过" and "E2E 改判驳回" in m2["content"], m2)
    check("驳回短信：未通过模板、变量「入驻申请」", sms_ok(sms_of(m2["id"]) if m2 else None, "rejected", "入驻申请", PHONE_A))

    print("— ② 校园学生认证驳回")
    edu.clear_limits()
    res = edu.api("POST", "/portal/user/studentAuth", {"realName": "E2E 测试", "school": MARK + " 大学", "college": "测试学院",
                                                        "degree": "2", "entryYear": 2024, "chsiCode": "E2E" + secrets.token_hex(6).upper(),
                                                        "contactPhone": PHONE_B, "track": "1"}, token=edu_token)
    check("B 在校园提交学生认证", ok(res), res.get("msg"))
    auth_b = edu.sql("select auth_id from portal_student_auth where create_by = %s order by create_time desc limit 1" % edu.user_id(PHONE_B))
    edu.clear_limits()
    res = edu_ops.api("PUT", "/portal/studentAuth/audit", {"authId": auth_b, "status": "2", "auditRemark": "E2E 学信网编号不对"}, token=edu_token)
    check("校园后台驳回认证", ok(res), res.get("msg"))
    time.sleep(1)
    mb = last_message(uid_b, "apply_result", "apply:edu:student:%s:2:%%" % auth_b)
    check("B 收到「学生认证未通过」（在校园版提交、带审核意见）", mb and mb["title"] == "学生认证未通过" and "校园版" in mb["content"]
          and "E2E 学信网编号不对" in mb["content"], mb)
    check("驳回短信：未通过模板、变量「学生认证」、发到 B", sms_ok(sms_of(mb["id"]) if mb else None, "rejected", "学生认证", PHONE_B))

    print("— ③ 算力申请审核结果")
    computes = ai.api("GET", "/portal/open/compute/list").get("data") or []
    cbody = {"computeId": str(computes[0]["computeId"]) if computes else None, "companyName": MARK + " 算力单位", "contactName": "测试",
             "contactPhone": PHONE_A, "quantity": 2, "durationMonths": 1, "purpose": "E2E 自动化测试，请忽略"}
    applies = []
    # 每份用不同的单位名找回编号：同一秒提交的两份 create_time 相同，按名字 + 时间会找回同一份
    for site, token, name in ((ai, ai_token, " 算力单位甲"), (ai, ai_token, " 算力单位乙"), (park, park_token, " 园区算力单位")):
        site.clear_limits()
        res = site.api("POST", "/portal/user/computeApply", dict(cbody, companyName=MARK + name), token=token)
        applies.append(ai.sql("select apply_id from portal_compute_apply where company_name = '%s%s' and status = '0' "
                              "order by create_time desc, apply_id desc limit 1" % (MARK, name)) if ok(res) else res.get("msg", ""))
    check("提交三份算力申请（两份在平台、一份在园区）", all(x.isdigit() for x in applies) and len(set(applies)) == 3, applies)
    for apply_id, status, remark in ((applies[0], "1", "E2E 通过"), (applies[1], "2", "E2E 资料不全"), (applies[2], "1", "")):
        ai.clear_limits()
        res = ops.api("PUT", "/portal/computeApply/audit", {"applyId": apply_id, "status": status, "auditRemark": remark}, token=ai_token)
        check("ai-ops 审核算力申请 %s → %s" % (apply_id, "通过" if status == "1" else "驳回"), ok(res), res.get("msg"))
    time.sleep(1)
    c1 = last_message(uid_a, "apply_result", "compute:%s:1" % applies[0])
    c2 = last_message(uid_a, "apply_result", "compute:%s:2" % applies[1])
    c3 = last_message(uid_a, "apply_result", "compute:%s:1" % applies[2])
    check("通过：「算力申请已通过」带规格", c1 and c1["title"] == "算力申请已通过" and "× 2 台 / 1 个月" in c1["content"], c1)
    check("驳回：「算力申请未通过」带审核意见", c2 and c2["title"] == "算力申请未通过" and "E2E 资料不全" in c2["content"], c2)
    check("园区转来的申请也通知到平台用户", c3 is not None, c3)
    check("三条算力短信：模板分别是通过 / 未通过 / 通过，变量「算力申请」",
          sms_ok(sms_of(c1["id"]) if c1 else None, "approved", "算力申请", PHONE_A)
          and sms_ok(sms_of(c2["id"]) if c2 else None, "rejected", "算力申请", PHONE_A)
          and sms_ok(sms_of(c3["id"]) if c3 else None, "approved", "算力申请", PHONE_A))
    ai.clear_limits()
    res = ops.api("PUT", "/portal/computeApply/audit", {"applyId": applies[0], "status": "2"}, token=ai_token)
    check("已审核的不能再审（也不会再通知）", not ok(res) and len(messages_of(uid_a, "and ref_key like 'compute:%s:%%'" % applies[0])) == 1, res.get("msg"))

    print("— ④ AI 办公咨询、采购合作（只发站内消息）")
    products = ai.api("GET", "/portal/open/office/list").get("data") or []
    ai.clear_limits()
    res = ai.api("POST", "/portal/user/office/lead", {"productId": str(products[0]["productId"]) if products else None, "leadType": "1",
                                                      "companyName": MARK + " 办公单位", "contactName": "测试", "contactPhone": PHONE_A,
                                                      "seats": 3, "message": "E2E 自动化测试，请忽略"}, token=ai_token)
    lead = ai.sql("select lead_id from portal_office_lead where company_name = '%s 办公单位' order by create_time desc limit 1" % MARK)
    check("A 提交 AI 办公咨询", ok(res) and lead.isdigit(), res.get("msg"))
    for status, note in (("1", "E2E 内部跟进记录甲"), ("1", "E2E 内部跟进记录乙"), ("2", "")):
        ai.clear_limits()
        res = ops.api("PUT", "/portal/officeLead/follow", {"leadId": lead, "status": status, "note": note}, token=ai_token)
        check("ai-ops 跟进线索（状态 %s）" % status, ok(res), res.get("msg"))
    time.sleep(1)
    om = messages_of(uid_a, "and ref_key like 'office:%s:%%'" % lead)
    check("改了两次状态 → 两条消息（只加跟进说明不通知）", [x["title"] for x in om] == ["AI 办公咨询跟进中", "AI 办公咨询已开通试用"], [x["title"] for x in om])
    check("跟进记录是内部信息，不进消息", all("内部跟进记录" not in x["content"] for x in om))
    check("AI 办公咨询不发短信", all(sms_of(x["id"], wait=False) is None for x in om))
    ai.clear_limits()
    res = ai.api("POST", "/portal/user/cooperationApply", {"coopType": "17", "orgName": MARK + " 采购单位", "contactName": "测试",
                                                           "contactPhone": PHONE_A, "content": "E2E 自动化测试，请忽略"}, token=ai_token)
    coop = ai.sql("select apply_id from portal_cooperation_apply where org_name = '%s 采购单位' order by create_time desc limit 1" % MARK)
    ai.clear_limits()
    res = ops.api("PUT", "/portal/cooperationApply/audit", {"applyId": coop, "status": "1", "auditRemark": "E2E 已安排对接"}, token=ai_token)
    check("ai-ops 处理采购合作申请", ok(res), res.get("msg"))
    time.sleep(1)
    cm = last_message(uid_a, "apply_progress", "coop:%s:1" % coop)
    check("「采购与合作申请已对接」带回复，不发短信", cm and "E2E 已安排对接" in cm["content"] and sms_of(cm["id"], wait=False) is None, cm)

    print("— ⑤ 券到账、快到期、到期作废（只发站内消息）")
    ai.clear_limits()
    res = ops.api("POST", "/portal/voucherRule", {"ruleName": MARK + " 算力券", "voucherType": "2", "amount": 1, "validDays": 30,
                                                 "scopeNote": "E2E 测试", "triggerEvent": "none", "remark": MARK}, token=ai_token)
    rule = ai.sql("select rule_id from portal_voucher_rule where remark = '%s' order by create_time desc limit 1" % MARK)
    check("临时券种（算力券，只用于批量发放）", ok(res) and rule.isdigit(), res.get("msg"))
    ai.clear_limits()
    res = ops.api("POST", "/portal/voucherBatch/preview", {"ruleId": rule, "targetType": "phones", "phones": PHONE_A, "edition": "ai",
                                                          "remark": MARK}, token=ai_token)
    ai.clear_limits()
    res2 = ops.api("POST", "/portal/voucherBatch/confirm", {"token": (res.get("data") or {}).get("token")}, token=ai_token)
    voucher = ""
    for _ in range(30):
        voucher = ai.sql("select voucher_id from portal_voucher where user_id = %s and rule_id = %s" % (uid_a, rule))
        if voucher.isdigit():
            break
        time.sleep(1)
    check("批量发放到 A", ok(res) and ok(res2) and voucher.isdigit(), (res.get("msg"), res2.get("msg")))
    time.sleep(1)
    vi = last_message(uid_a, "voucher_issued", "voucher:%s:issued" % voucher)
    check("「收到「…算力券」1 元」带到期时间，不发短信", vi and vi["title"].endswith("1 元") and "到期" in vi["content"]
          and vi["category"] == "wallet" and sms_of(vi["id"], wait=False) is None, vi)
    ai.sql("update portal_voucher set expire_time = date_add(now(), interval 3 day), create_time = date_sub(now(), interval 20 day) "
           "where voucher_id = %s" % voucher)
    for i in range(2):
        ai.clear_limits()
        res = ops.api("POST", "/portal/voucher/expire/run", token=ai_token)
    ve = messages_of(uid_a, "and ref_key = 'voucher:%s:expiring'" % voucher)
    check("7 天内到期：提醒一次（跑两遍也只一条）", ok(res) and len(ve) == 1 and "天内到期" in ve[0]["title"], ve)
    ai.sql("update portal_voucher set expire_time = date_sub(now(), interval 1 minute) where voucher_id = %s" % voucher)
    ai.clear_limits()
    res = ops.api("POST", "/portal/voucher/expire/run", token=ai_token)
    vv = last_message(uid_a, "voucher_voided", "voucher:%s:voided" % voucher)
    check("到期作废：「…已到期」，写明作废的金额", ok(res) and vv and vv["title"].endswith("已到期") and "1 元已作废" in vv["content"], vv)
    no_sms = ai.sql("select count(*) from portal_sms_log s join portal_message m on m.message_id = s.message_id "
                    "where m.user_id = %s and m.category = 'wallet'" % uid_a)
    check("券相关的消息都没有短信", no_sms == "0", no_sms)

    print("— ⑥ 我的消息")
    total_a = len(messages_of(uid_a))
    res = ai.api("GET", "/portal/user/message/list", token=ai_token, params={"pageNum": 1, "pageSize": 50})
    rows = (res.get("data") or {}).get("rows") or []
    check("列表：共 %d 条，新的在前" % total_a, ok(res) and res["data"]["total"] == total_a and len(rows) == total_a
          and rows[0]["createTime"] >= rows[-1]["createTime"], res.get("msg"))
    check("给用户的列表不带收件人和去重键", all("refKey" not in r or r.get("refKey") is None for r in rows) and all(r.get("userId") is None for r in rows))
    wallet_n = len(messages_of(uid_a, "and category = 'wallet'"))
    res = ai.api("GET", "/portal/user/message/list", token=ai_token, params={"pageNum": 1, "pageSize": 50, "category": "wallet"})
    check("按类别：钱包与券 %d 条（到账、快到期、到期）" % wallet_n, ok(res) and wallet_n >= 3
          and {r["category"] for r in res["data"]["rows"]} == {"wallet"} and res["data"]["total"] == wallet_n,
          (res.get("data") or {}).get("total"))
    res = ai.api("GET", "/portal/user/message/unread", token=ai_token)
    check("未读数 = 全部（还没读过）", ok(res) and res["data"]["count"] == total_a, res.get("data"))
    # 门户轻部署（10-28 起）：园区、校园后端还没带上 2B 时没有铃铛接口（404），这几项标为「等门户发版」；接口在但结果不对照样算失败
    res = park.api("GET", "/portal/user/message/unread", token=park_token)
    park_bell = res.get("code") != 404
    if park_bell:
        check("⑦ 园区铃铛的未读数与平台一致", ok(res) and res["data"]["count"] == total_a, res.get("data"))
        res = park.api("GET", "/portal/user/message/list", token=park_token, params={"pageNum": 1, "pageSize": 10})
        check("⑦ 门户不提供消息列表（指向 AI 平台）", not ok(res) and "AI 平台" in (res.get("msg") or ""), res.get("msg"))
    else:
        waiting.extend(["园区铃铛未读数", "门户不提供消息列表", "园区铃铛跟着清零"])
        print("  · 等门户发版：园区后端还没带上 2B（铃铛接口 404），园区铃铛 3 项不测")
    res = edu.api("GET", "/portal/user/message/unread", token=edu_token)
    if res.get("code") != 404:
        check("⑦ 校园铃铛的未读数与平台一致（B 1 条）", ok(res) and res["data"]["count"] == 1, res.get("data"))
    else:
        waiting.append("校园铃铛未读数")
        print("  · 等门户发版：校园后端还没带上 2B（铃铛接口 404），校园铃铛 1 项不测")
    first = rows[0]["messageId"] if rows else "0"
    ai.clear_limits()
    res = ai.api("PUT", "/portal/user/message/%s/read" % first, token=ai_token)
    res2 = ai.api("GET", "/portal/user/message/unread", token=ai_token)
    check("标一条已读：未读数减 1", ok(res) and res2["data"]["count"] == total_a - 1, res2.get("data"))
    res = ai.api("GET", "/portal/user/message/list", token=ai_token, params={"pageNum": 1, "pageSize": 50, "unread": "true"})
    check("只看未读：少了那一条", ok(res) and res["data"]["total"] == total_a - 1 and all(r["readFlag"] == "0" for r in res["data"]["rows"]))
    b_msg = mb["id"] if mb else "0"
    ai.clear_limits()
    ai.api("PUT", "/portal/user/message/%s/read" % b_msg, token=ai_token)
    check("不能标别人的消息", ai.sql("select read_flag from portal_message where message_id = %s" % b_msg) == "0")
    ai.clear_limits()
    res = ai.api("PUT", "/portal/user/message/read-all", token=ai_token)
    res2 = ai.api("GET", "/portal/user/message/unread", token=ai_token)
    check("全部已读：标了 %d 条，未读数 0" % (total_a - 1), ok(res) and res.get("data") == total_a - 1 and res2["data"]["count"] == 0,
          (res.get("data"), res2.get("data")))
    if park_bell:
        res = park.api("GET", "/portal/user/message/unread", token=park_token)
        check("⑦ 园区铃铛跟着变成 0", ok(res) and res["data"]["count"] == 0, res.get("data"))

    print("— ⑧ 运营后台")
    res = ops.api("GET", "/portal/notify/message/list", token=ai_token, params={"phone": PHONE_A, "pageNum": 1, "pageSize": 50})
    mrows = (res.get("data") or {}).get("rows") or []
    check("消息列表：按手机号查到 A 的 %d 条（带收件人）" % total_a, ok(res) and res["data"]["total"] == total_a
          and all(r.get("phone") == PHONE_A for r in mrows), (res.get("data") or {}).get("total"))
    with_sms = [r for r in mrows if r.get("smsStatus")]
    check("审核结果类带短信状态（入驻 2 条 + 算力 3 条）", len(with_sms) == 5 and {r["smsStatus"] for r in with_sms} <= set(SMS_DONE),
          [(r["title"], r.get("smsStatus")) for r in with_sms])
    res = ops.api("GET", "/portal/notify/sms/list", token=ai_token, params={"phone": PHONE_A, "pageNum": 1, "pageSize": 50})
    srows = (res.get("data") or {}).get("rows") or []
    check("短信记录：A 5 条，带对应消息标题", ok(res) and len(srows) == 5 and all(r.get("title") for r in srows),
          [(r.get("title"), r.get("status")) for r in srows])
    ai.clear_limits()
    res = ops.api("POST", "/portal/notify/sms/test", {"phone": PHONE_A, "templateKey": "approved"}, token=ai_token)
    check("发测试短信：测试号码不真发（空跑或测试号码不发）", ok(res) and (res.get("data") or {}).get("status") in SMS_DONE, res.get("data"))
    ai.clear_limits()
    res = ops.api("POST", "/portal/notify/sms/test", {"phone": "12345", "templateKey": "approved"}, token=ai_token)
    check("发测试短信：手机号格式不对拒绝", not ok(res), res.get("msg"))
    res = ops.api("GET", "/portal/notify/message/list", token=ai_token_b, params={"pageNum": 1, "pageSize": 1})
    check("没有权限的账号看不到消息通知", not ok(res), res.get("code"))

    sent = ai.sql("select count(*) from portal_sms_log where (phone like '138000000%' or user_id in (" + uid_a + "," + uid_b + ")) "
                  "and (status = '1' or ifnull(biz_id, '') <> '')")
    check("测试号码没有任何一条真的发出去", sent == "0", sent)


def cleanup():
    ids = [x for x in (ai.user_id(p) for p in (PHONE_A, PHONE_B)) if x]
    if ids:
        id_list = ",".join(ids)
        ai.sql("delete from portal_voucher_log where user_id in (%s)" % id_list)
        ai.sql("delete from portal_voucher where user_id in (%s)" % id_list)
        ai.sql("delete from portal_wallet_account where user_id in (%s)" % id_list)
        ai.sql("delete from portal_user_site where user_id in (%s)" % id_list)
        ai.sql("delete from portal_apply_summary where platform_user_id in (%s)" % id_list)
    ai.sql("delete from portal_voucher_batch where remark = '%s'" % MARK)
    ai.sql("delete from portal_voucher_rule where remark = '%s'" % MARK)
    ai.sql("delete from portal_compute_apply where company_name like '%s%%'" % MARK)
    ai.sql("delete from portal_office_lead where company_name like '%s%%'" % MARK)
    ai.sql("delete from portal_cooperation_apply where org_name like '%s%%'" % MARK)
    for site, phone in ((park, PHONE_A), (edu, PHONE_B)):
        uid = site.user_id(phone)
        if uid:
            site.sql("delete from portal_opc_apply where create_by = %s" % uid)
            if site is edu:
                site.sql("delete from portal_student_auth where create_by = %s" % uid)
    ai.sql("delete from portal_apply_summary where title like '%s%%'" % MARK)
    for site in (ai, park, edu):
        revoke(site)
    for phone in (PHONE_A, PHONE_B):
        # 消息和短信记录在 cleanup_phone 里按平台用户一起删
        cleanup_phone(phone)


if __name__ == "__main__":
    cleanup()
    try:
        main()
    finally:
        cleanup()
        left = ai.sql("select count(*) from portal_message where user_id not in (select user_id from sys_user)")
        print("  清理：测试账号剩 %d 个，没有收件人的消息 %s 条" % (sum(1 for p in (PHONE_A, PHONE_B) if ai.user_id(p)), left))
    print("\n%d/%d 通过%s" % (sum(results), len(results), "，另有 %d 项等门户发版（%s）" % (len(waiting), "、".join(waiting)) if waiting else ""))
    sys.exit(0 if all(results) else 1)

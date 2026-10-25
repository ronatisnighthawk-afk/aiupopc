#!/usr/bin/env python3
"""算力超市、智能体、模型目录收口与算力申请的端到端测试（在服务器上跑；门户需处于短信测试模式）。

用法：python3 /opt/aiupopc-platform/compute-e2e.py ai|park|edu
ai 为公共 AI 平台；park / edu 走各自门户（测试账号走统一认证：在 AI 平台注册，用平台票据登录到门户）。
目录只在平台库一份：三个站点的算力、智能体、模型列表和首页聚合都要与平台库一致；
算力申请无论从哪个站点提交都写进平台库，并记下来源站点、来源版本和该版本里的用户。
覆盖：目录一致、未登录不能申请、提交、我的申请、取消、不能重复取消、不能取消别人的申请、内部接口不对外。
用临时手机号 13800000006 与单位「E2E 算力测试单位」，结束时删除测试申请和测试账号。
"""
import sys

import e2e_common
from e2e_common import Site

EDITION = sys.argv[1] if len(sys.argv) > 1 else "ai"
if EDITION not in e2e_common.SITES:
    raise SystemExit("用法：%s ai|park|edu" % sys.argv[0])
PHONE = "13800000006"
COMPANY = "E2E 算力测试单位"
COMPUTE_ID = "1777850000000000004"  # 开发调试 · RTX 4090 24G（合并后的平台目录）
OTHERS_APPLY = "1777891000000000002"  # 园区版迁入的演示申请，属于别人

results = []


def check(name, ok, detail=""):
    results.append(ok)
    print("  %s %s%s" % ("✓" if ok else "✗", name, ("  (" + str(detail)[:160] + ")") if detail else ""))


def ids(rows, key):
    return sorted(str(row.get(key)) for row in rows or [])


def main():
    site = Site(EDITION)
    ai = site if EDITION == "ai" else Site("ai")
    print("[%s] %s" % (EDITION, site.host))

    print("— 目录只在平台库一份")
    for path, table, key in (("/portal/open/compute/list", "portal_compute", "computeId"),
                             ("/portal/open/agent/list", "portal_agent", "agentId"),
                             ("/portal/open/model/list", "portal_model", "modelId")):
        res = site.api("GET", path)
        want = sorted(x for x in ai.sql("select %s from %s where status = '0'" % (key_column(key), table)).split("\n") if x)
        got = ids(res.get("data"), key)
        check("%s 与平台库一致（%d 条）" % (path, len(want)), res.get("code") == 200 and got == want and len(want) > 0,
              "" if got == want else "站点 %d 条 / 平台 %d 条" % (len(got), len(want)))
    home = (site.api("GET", "/portal/open/home").get("data") or {})
    platform_computes = set(x for x in ai.sql("select compute_id from portal_compute where status = '0'").split("\n") if x)
    platform_agents = set(x for x in ai.sql("select agent_id from portal_agent where status = '0'").split("\n") if x)
    check("首页推荐算力来自平台目录", bool(home.get("computes")) and set(ids(home.get("computes"), "computeId")) <= platform_computes,
          len(home.get("computes") or []))
    check("首页推荐智能体来自平台目录", bool(home.get("agents")) and set(ids(home.get("agents"), "agentId")) <= platform_agents,
          len(home.get("agents") or []))

    print("— 算力申请")
    body = {"computeId": COMPUTE_ID, "companyName": COMPANY, "contactName": "测试", "contactPhone": PHONE,
            "quantity": 1, "durationMonths": 1, "purpose": "E2E 自动化测试，请忽略"}
    res = site.api("POST", "/portal/user/computeApply", body)
    check("未登录不能提交", res.get("code") != 200, res.get("msg"))

    reg, token = e2e_common.test_user(site, PHONE)
    check("测试账号登录（%s）" % ("平台" if EDITION == "ai" else "统一认证"), bool(token), reg.get("msg"))
    if not token:
        return
    uid = site.user_id(PHONE)

    res = site.api("POST", "/portal/user/computeApply", body, token=token)
    check("提交申请", res.get("code") == 200, res.get("msg"))
    row = ai.sql("select apply_id, ifnull(ext_source,''), ifnull(ext_user_id,''), ifnull(source_host,''), ifnull(create_by,''), status "
                 "from portal_compute_apply where company_name = '%s' order by create_time desc limit 1" % COMPANY)
    parts = row.split("\t") if row else []
    check("申请写进了平台库", len(parts) == 6, row)
    if len(parts) != 6:
        return
    apply_id, ext_source, ext_user_id, source_host, create_by, status = parts
    if EDITION == "ai":
        check("平台用户：按提交人记录，没有外站来源", ext_source == "" and create_by == uid, row)
    else:
        check("来源版本与该版本里的用户ID", ext_source == EDITION and ext_user_id == uid, row)
    check("来源站点是 %s" % site.host, source_host == site.host, source_host)
    check("状态待审核", status == "0", status)
    if EDITION != "ai":
        local = site.sql("select count(*) from portal_compute_apply where company_name = '%s'" % COMPANY)
        check("门户本地库没有写入", local == "0", local)

    res = site.api("GET", "/portal/user/computeApply/list", token=token, params={"pageNum": 1, "pageSize": 10})
    rows = (res.get("data") or {}).get("rows") or []
    check("我的申请能看到这条", any(str(r.get("applyId")) == apply_id for r in rows), len(rows))
    check("我的申请只有自己的", all(r.get("companyName") == COMPANY for r in rows), [r.get("companyName") for r in rows])

    res = site.api("PUT", "/portal/user/computeApply/%s/cancel" % OTHERS_APPLY, token=token)
    other = ai.sql("select status from portal_compute_apply where apply_id = %s" % OTHERS_APPLY)
    check("不能取消别人的申请", res.get("code") != 200 and other == "0", "%s / 状态 %s" % (res.get("msg"), other))

    res = site.api("PUT", "/portal/user/computeApply/%s/cancel" % apply_id, token=token)
    status = ai.sql("select status from portal_compute_apply where apply_id = %s" % apply_id)
    check("取消申请", res.get("code") == 200 and status == "3", "%s / 状态 %s" % (res.get("msg"), status))
    res = site.api("PUT", "/portal/user/computeApply/%s/cancel" % apply_id, token=token)
    check("已取消的不能再取消", res.get("code") != 200, res.get("msg"))

    print("— 内部接口不对外")
    res = site.api("GET", "/portal/internal/compute/apply/list", params={"extUserId": uid})
    check("门户域名访问不到平台内部接口", res.get("code") != 200, res.get("code"))


def key_column(key):
    return {"computeId": "compute_id", "agentId": "agent_id", "modelId": "model_id"}[key]


if __name__ == "__main__":
    try:
        main()
    finally:
        Site("ai").sql("delete from portal_compute_apply where company_name = '%s'" % COMPANY)
        e2e_common.cleanup_phone(PHONE)
    print("\n%d/%d 通过" % (sum(results), len(results)))
    sys.exit(0 if all(results) else 1)

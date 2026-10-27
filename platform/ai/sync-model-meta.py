#!/usr/bin/env python3
"""把 AI 平台模型目录里的简介同步到模型聚合平台（new-api）的模型元数据，让模型广场（api.aiupopc.cn/pricing）不再显示「暂无描述」。

来源：公共 AI 平台库 portal_model（ai-ops「能力目录 → 模型管理」维护，简介由 model-descriptions.sql 补齐）。
目标：new-api 库的 models 表（rc.46 的管理令牌没有 model:read/write 权限，所以直接写库，和 newapi-brand.sql 一样）。
规则：只处理上架的模型；new-api 里没有元数据的新建一条（带厂商、标签，关掉「同步官方元数据」以免被覆盖）；
已有元数据但简介为空的补上简介；在 new-api 后台改过的简介不覆盖。可重复执行。new-api 约一分钟内刷新模型广场。
用法（服务器，deploy-platform.sh 会自动执行）：python3 /opt/aiupopc-platform/ruoyi/sync-model-meta.py
"""
import subprocess
import sys
import time

PLATFORM_DIR = "/opt/aiupopc-platform/ruoyi"
NEWAPI_DIR = "/opt/aiupopc-platform/newapi"
# new-api 内置厂商的编号（模型广场按它显示厂商名和图标）
VENDORS = {"阿里巴巴": -1022, "DeepSeek": -1005, "字节跳动": -1016, "Moonshot": -1011}
# portal_model.model_type → 模型广场的标签
TYPES = {"1": "文本", "2": "多模态", "3": "图像", "4": "视频", "5": "语音", "6": "向量"}


def platform_models():
    sql = ("select model_name, model_type, ifnull(vendor, ''), replace(replace(ifnull(description, ''), '\\t', ' '), '\\n', ' ') "
           "from portal_model where status = '0' order by sort")
    out = subprocess.run(["docker", "compose", "exec", "-T", "platform-mysql", "sh", "-c",
                          'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot -N -B --default-character-set=utf8mb4 ry-vue -e "$0"', sql],
                         cwd=PLATFORM_DIR, capture_output=True, text=True, stdin=subprocess.DEVNULL, check=True).stdout
    rows = []
    for line in out.splitlines():
        parts = line.split("\t")
        if len(parts) == 4 and parts[0]:
            rows.append(parts)
    return rows


def quote(text):
    # 美元符号引号：简介里不会出现 $meta$
    assert "$meta$" not in text
    return "$meta$" + text + "$meta$"


def tags_of(name, model_type):
    tags = [TYPES.get(model_type, "")]
    if "code" in name or "coder" in name:
        tags.append("编程")
    return ",".join(t for t in tags if t)


def main():
    rows = platform_models()
    if not rows:
        print("  平台模型目录为空，跳过")
        return
    now = int(time.time())
    statements = ["begin;"]
    for name, model_type, vendor, desc in rows:
        vendor_id = VENDORS.get(vendor)
        statements.append(
            "insert into models (model_name, description, tags, vendor_id, status, sync_official, name_rule, created_time, updated_time) "
            "select %s, %s, %s, %s, 1, 0, 0, %d, %d where not exists "
            "(select 1 from models where model_name = %s and deleted_at is null);"
            % (quote(name), quote(desc), quote(tags_of(name, model_type)), "null" if vendor_id is None else vendor_id, now, now, quote(name)))
        if desc:
            statements.append(
                "update models set description = %s, updated_time = %d where model_name = %s and deleted_at is null "
                "and coalesce(description, '') = '';" % (quote(desc), now, quote(name)))
    statements.append("commit;")
    statements.append("select count(*) || ' 个模型有元数据，' || count(*) filter (where coalesce(description, '') <> '') || ' 个有简介' "
                      "from models where deleted_at is null;")
    out = subprocess.run(["docker", "compose", "exec", "-T", "postgres", "psql", "-U", "newapi", "-d", "new-api", "-At",
                          "-v", "ON_ERROR_STOP=1", "-q"],
                         cwd=NEWAPI_DIR, input="\n".join(statements), capture_output=True, text=True)
    if out.returncode != 0:
        print("  写入失败：" + out.stderr.strip(), file=sys.stderr)
        sys.exit(1)
    print("  模型聚合平台：平台目录 %d 个上架模型；%s" % (len(rows), out.stdout.strip().splitlines()[-1]))


if __name__ == "__main__":
    main()

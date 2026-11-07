-- 公共 AI 平台运营后台（ai-ops）：钱包与券补、申请中心的菜单、字典与默认券种（路线图第二步 2A，2026-10-26）。
-- 表结构在 RuoYi-Vue-Plus/script/sql/portal-wallet.sql（三个库一致）；本文件只给平台库，由 deploy-platform.sh 每次部署执行，可重复执行。
-- 默认的两个券种自动发放都是关闭的、面值为 0：补贴标准与园区、学校谈定后，在「钱包与券补 → 券种与规则」填好金额和有效期再开启。
SET NAMES utf8mb4;

-- 字典
insert ignore into sys_dict_type values(1779010000000000001, '券种', 'portal_voucher_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '模型券充进 Token 余额，算力券审批算力申请时抵扣');
insert ignore into sys_dict_type values(1779010000000000002, '券状态', 'portal_voucher_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_type values(1779010000000000003, '自动发券时机', 'portal_voucher_trigger', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '门户审核通过时自动发券');
insert ignore into sys_dict_type values(1779010000000000004, '记入版本', 'portal_voucher_edition', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '券补报表按版本统计');
insert ignore into sys_dict_type values(1779010000000000005, '批量发券状态', 'portal_voucher_batch_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_type values(1779010000000000006, '申请类型', 'portal_apply_kind', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '申请中心统一跟进的四类申请');

insert ignore into sys_dict_data values(1779020000000000001, 1, '模型券', '1', 'portal_voucher_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000002, 2, '算力券', '2', 'portal_voucher_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000011, 1, '可用', '0', 'portal_voucher_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000012, 2, '已用完', '1', 'portal_voucher_status', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000013, 3, '已过期', '2', 'portal_voucher_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000014, 4, '已作废', '3', 'portal_voucher_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000021, 1, '只用于批量发放', 'none', 'portal_voucher_trigger', '', 'info', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000022, 2, '园区版入驻审核通过', 'park_settle', 'portal_voucher_trigger', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000023, 3, '校园版学生认证通过', 'edu_student', 'portal_voucher_trigger', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000024, 4, '校园版加入申请通过', 'edu_settle', 'portal_voucher_trigger', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000031, 1, '园区版', 'park', 'portal_voucher_edition', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000032, 2, '校园版', 'edu', 'portal_voucher_edition', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000033, 3, 'AI 平台', 'ai', 'portal_voucher_edition', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000041, 1, '发放中', '0', 'portal_voucher_batch_status', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000042, 2, '已完成', '1', 'portal_voucher_batch_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000043, 3, '部分失败', '2', 'portal_voucher_batch_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000051, 1, 'AI 办公咨询', 'office', 'portal_apply_kind', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000052, 2, '算力申请', 'compute', 'portal_apply_kind', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000053, 3, '采购与合作', 'coop', 'portal_apply_kind', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000054, 4, '入驻申请', 'settle', 'portal_apply_kind', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1779020000000000055, 5, '学生认证', 'student', 'portal_apply_kind', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- 菜单：申请中心（一级）、钱包与券补（券种与规则、批量发放、券记录、券补报表）
insert ignore into sys_menu values(1779000000000000001, '申请中心', 0, 0, 'applyCenter', 'portal/applyCenter/index', '', 'N', 'Y', 'C', '0', '0', 'portal:applyCenter:list', 'list', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'AI 办公咨询、算力申请、采购合作、入驻与学生认证统一跟进');
insert ignore into sys_menu values(1779000000000000002, '钱包与券补', 0, 2, 'wallet', null, '', 'N', 'Y', 'M', '0', '0', '', 'money', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '券种与发放规则、批量发放、券记录与券补报表');
insert ignore into sys_menu values(1779000000000000011, '券种与规则', 1779000000000000002, 1, 'voucherRule', 'portal/voucherRule/index', '', 'N', 'Y', 'C', '0', '0', 'portal:voucherRule:list', 'documentation', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '券种、面值、有效期、用途与自动发放时机');
insert ignore into sys_menu values(1779000000000000012, '批量发放', 1779000000000000002, 2, 'voucherBatch', 'portal/voucherBatch/index', '', 'N', 'Y', 'C', '0', '0', 'portal:voucherBatch:list', 'guide', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '按版本或手机号名单批量发券，先预览再确认');
insert ignore into sys_menu values(1779000000000000013, '券记录', 1779000000000000002, 3, 'voucher', 'portal/voucher/index', '', 'N', 'Y', 'C', '0', '0', 'portal:voucher:list', 'list', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '每张券的剩余、到期与作废');
insert ignore into sys_menu values(1779000000000000014, '券补报表', 1779000000000000002, 4, 'voucherReport', 'portal/voucherReport/index', '', 'N', 'Y', 'C', '0', '0', 'portal:voucherReport:list', 'chart', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '按版本、时间段统计发放、使用、作废的金额和人数');
insert ignore into sys_menu values(1779000000000000101, '申请查询', 1779000000000000001, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:applyCenter:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1779000000000000111, '券种查询', 1779000000000000011, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:voucherRule:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1779000000000000112, '券种新增', 1779000000000000011, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:voucherRule:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1779000000000000113, '券种修改', 1779000000000000011, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:voucherRule:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '含开启、关闭自动发放');
insert ignore into sys_menu values(1779000000000000114, '券种删除', 1779000000000000011, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:voucherRule:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1779000000000000121, '批次查询', 1779000000000000012, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:voucherBatch:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1779000000000000122, '批量发券', 1779000000000000012, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:voucherBatch:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '预览并确认发放');
insert ignore into sys_menu values(1779000000000000131, '券查询', 1779000000000000013, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:voucher:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1779000000000000132, '券作废', 1779000000000000013, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:voucher:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '手动作废，模型券回收 min(券剩余, 余额)');
insert ignore into sys_menu values(1779000000000000133, '券导出', 1779000000000000013, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:voucher:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1779000000000000134, '到期处理', 1779000000000000013, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:voucher:expire', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '立即执行一次记账与到期作废（平时每小时自动执行）');
insert ignore into sys_menu values(1779000000000000141, '报表查询', 1779000000000000014, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:voucherReport:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1779000000000000142, '报表导出', 1779000000000000014, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:voucherReport:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1779000000000000143, '客户账本导出', 1779000000000000014, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:wallet:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '按日或按月导出客户入账与消耗 CSV');

-- 一级菜单顺序：申请中心、AI 办公与充值、钱包与券补、能力目录、企业采购与合作
update sys_menu set order_num = 1 where menu_id = 1778000000000000001 and order_num = 0;
update sys_menu set order_num = 3 where menu_id = 1777900000000000004 and order_num = 1;
update sys_menu set order_num = 4 where menu_id = 1777900000000000003 and order_num = 2;

-- 默认券种：都不自动发放、面值为 0，补贴标准谈定后再填写并开启
insert ignore into portal_voucher_rule (rule_id, rule_name, voucher_type, amount, valid_days, scope_note, trigger_event, status, sort,
                                        create_dept, create_by, create_time, remark)
values (1779300000000000001, '入驻模型券', '1', 0, 90, '模型 API 调用与 AIGC 创作通用，先扣券、后扣余额', 'park_settle', '1', 1,
        1761000000000000103, 1761100000000000001, sysdate(), '园区版入驻审核通过时自动发放。补贴标准与园区谈定后填写面值、有效期，再开启'),
       (1779300000000000002, '学生认证 AI 额度', '1', 0, 180, '模型 API 调用与 AIGC 创作通用，先扣券、后扣余额', 'edu_student', '1', 2,
        1761000000000000103, 1761100000000000001, sysdate(), '校园版学生认证通过时自动发放。补贴标准与学校谈定后填写面值、有效期，再开启');

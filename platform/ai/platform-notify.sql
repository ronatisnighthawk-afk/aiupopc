-- 公共 AI 平台运营后台（ai-ops）：消息通知的菜单（路线图第二步 2B 前半，2026-10-27）。
-- 表结构在 RuoYi-Vue-Plus/script/sql/portal-notify.sql（三个库一致）；本文件只给平台库，由 deploy-platform.sh 每次部署执行，可重复执行。
-- 「消息通知」：发出去的站内消息、通知短信的发送记录（含模板批下来之前的「空跑」），以及模板批下来后用来实测的「发测试短信」。
SET NAMES utf8mb4;

insert ignore into sys_menu values(1779500000000000001, '消息通知', 0, 5, 'notify', 'portal/notify/index', '', 'N', 'Y', 'C', '0', '0', 'portal:notify:list', 'message', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '站内消息与通知短信的发送记录（审核结果短信、空跑、失败重试）');
insert ignore into sys_menu values(1779500000000000101, '通知查询', 1779500000000000001, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:notify:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1779500000000000102, '发测试短信', 1779500000000000001, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:notify:test', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '用审核结果模板给指定手机号发一条（模板批下来后实测）');

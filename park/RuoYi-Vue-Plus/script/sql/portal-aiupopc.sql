-- ----------------------------
-- AIupOPC 社区（通用版）：字典、菜单、表结构调整
-- 在 portal.sql、portal-xiongan.sql、portal-campus.sql 之后执行；可重复执行（只改结构和配置，不动业务数据）
-- 演示数据在 portal-aiupopc-demo.sql，只在新环境初始化时导入
-- ----------------------------
SET NAMES utf8mb4;

-- ----------------------------
-- 1、表结构
-- ----------------------------
-- 服务大厅、政策辅导、活动报名的类型编码是两位数
alter table portal_cooperation_apply modify coop_type varchar(2) default '1'
    comment '类型（1算力合作 2模型合作 3智能体/应用上架 4场景与项目订单 5校企人才共育 6投融资合作 7需求与帮助 8社区共建/预约演示 9其他 11-18服务大厅 19政策申报辅导 20活动报名）';
alter table portal_job modify city varchar(50) default '线上交付' comment '交付方式 / 工作地点';
alter table portal_job modify job_type char(1) default '1'
    comment '需求类型（1企业AI需求 2内容创作任务 3电商服务任务 4商品货盘 5产业场景 6人才招聘）';
alter table portal_job modify track char(1) default null comment '产业方向（1 AI+电商营销 2 AI+数字内容 3 AI应用开发 4 AI+产业升级）';
alter table portal_job_apply modify status char(1) default '0' comment '状态（0已报名 1已选定承接 2未入选 3已撤回）';
alter table portal_member modify track char(1) default null comment '主攻方向（1 AI+电商营销 2 AI+数字内容 3 AI应用开发 4 AI+产业升级）';
alter table portal_member modify show_school char(1) default 'N' comment '是否公开入驻主体名称（Y是 N否），只对已入驻成员生效';

-- 门户用户在 Token 平台（new-api）的账号：第一次用到 AI 能力时自动开通，密码和令牌加密保存
create table if not exists portal_newapi_account (
    user_id          bigint(20)   not null                 comment '门户用户ID',
    newapi_user_id   bigint(20)   not null                 comment 'Token 平台用户ID',
    newapi_username  varchar(64)  not null                 comment 'Token 平台用户名',
    password_enc     varchar(255) default null             comment 'Token 平台密码（加密）',
    token_key_enc    varchar(255) default null             comment '令牌 key（加密）',
    trial_quota      bigint(20)   default 0                comment '开通时赠送的体验额度（500000 = 1 美元）',
    create_time      datetime     default null             comment '创建时间',
    update_time      datetime     default null             comment '更新时间',
    primary key (user_id),
    unique key uk_newapi_user (newapi_user_id)
) engine=innodb comment = '门户用户的 Token 平台账号';
alter table portal_work modify track char(1) default null comment '方向（1 AI+电商营销 2 AI+数字内容 3 AI应用开发 4 AI+产业升级）';

-- 学生认证模块已移除
drop table if exists portal_student_auth;

-- ----------------------------
-- 2、字典
-- ----------------------------
-- 内容分类：门户按分类拆成政策服务、活动培训、成果案例、通知公告几个频道
update sys_dict_type set dict_name = '内容分类', remark = '门户内容分类，对应政策服务、活动培训、成果案例、通知公告等频道' where dict_type = 'portal_news_category';
update sys_dict_data set dict_label = '社区动态', list_class = 'primary' where dict_code = 1777600000000000011;
update sys_dict_data set dict_label = '政策解读', list_class = 'success' where dict_code = 1777600000000000012;
update sys_dict_data set dict_label = '行业观察', list_class = 'info' where dict_code = 1777600000000000013;
update sys_dict_data set dict_label = '活动培训', list_class = 'warning' where dict_code = 1777600000000000014;
insert ignore into sys_dict_data values(1777800000000000001, 5, '成果案例', '5', 'portal_news_category', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777800000000000002, 6, '通知公告', '6', 'portal_news_category', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- 需求类型
update sys_dict_type set dict_name = '需求类型', remark = '供需大厅需求类型' where dict_type = 'portal_job_type';
update sys_dict_data set dict_label = '企业 AI 需求', list_class = 'primary' where dict_code = 1777600000000000121;
update sys_dict_data set dict_label = '内容创作任务', list_class = 'success' where dict_code = 1777600000000000122;
update sys_dict_data set dict_label = '电商服务任务', list_class = 'warning' where dict_code = 1777600000000000123;
insert ignore into sys_dict_data values(1777800000000000011, 4, '商品货盘', '4', 'portal_job_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777800000000000012, 5, '产业场景', '5', 'portal_job_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777800000000000013, 6, '人才招聘', '6', 'portal_job_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- 承接报名状态
update sys_dict_type set dict_name = '承接报名状态', remark = '供需大厅承接报名与招聘投递的处理状态' where dict_type = 'portal_job_apply_status';
update sys_dict_data set dict_label = '已报名' where dict_code = 1777600000000000151;
update sys_dict_data set dict_label = '已选定承接' where dict_code = 1777600000000000152;
update sys_dict_data set dict_label = '未入选' where dict_code = 1777600000000000153;
update sys_dict_data set dict_label = '已撤回' where dict_code = 1777600000000000154;

-- 服务与合作类型
update sys_dict_type set dict_name = '服务与合作类型', remark = '服务大厅、社区共建、政策辅导与活动报名' where dict_type = 'portal_coop_type';
update sys_dict_data set dict_label = '智能体/应用上架' where dict_code = 1777600000000000143;
update sys_dict_data set dict_sort = 99 where dict_code = 1777600000000000148;
insert ignore into sys_dict_data values(1777800000000000021, 8, '社区共建/预约演示', '8', 'portal_coop_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777800000000000022, 11, '工商注册', '11', 'portal_coop_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777800000000000023, 12, '财税代账', '12', 'portal_coop_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777800000000000024, 13, '法律咨询', '13', 'portal_coop_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777800000000000025, 14, '知识产权', '14', 'portal_coop_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777800000000000026, 15, '融资对接', '15', 'portal_coop_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777800000000000027, 16, '空间工位', '16', 'portal_coop_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777800000000000028, 17, '算力与模型', '17', 'portal_coop_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777800000000000029, 18, '人才招聘', '18', 'portal_coop_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777800000000000030, 19, '政策申报辅导', '19', 'portal_coop_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777800000000000031, 20, '活动报名', '20', 'portal_coop_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- 入驻：主体类型、入驻形式
update sys_dict_data set dict_label = '自然人创业者（拟注册）' where dict_code = 1777600000000000091;
update sys_dict_type set dict_name = '入驻形式', remark = 'OPC 入驻形式' where dict_type = 'portal_opc_settle_type';
update sys_dict_data set dict_label = '线下工位入驻' where dict_code = 1777600000000000111;
update sys_dict_data set dict_label = '集群注册入驻' where dict_code = 1777600000000000112;

-- 产业方向（赛道），沿用原字典类型编码
update sys_dict_type set dict_name = '产业方向', remark = '需求、作品与成员主页共用的产业方向' where dict_type = 'portal_student_track';
update sys_dict_data set dict_label = 'AI+电商营销' where dict_code = 1777600000000000169;
update sys_dict_data set dict_label = 'AI+数字内容' where dict_code = 1777600000000000170;
update sys_dict_data set dict_label = 'AI 应用开发' where dict_code = 1777600000000000171;
update sys_dict_data set dict_label = 'AI+产业升级' where dict_code = 1777600000000000172;

-- 学生认证用的学历层次不再需要
delete from sys_dict_data where dict_type = 'portal_student_degree';
delete from sys_dict_type where dict_type = 'portal_student_degree';

-- ----------------------------
-- 3、后台菜单：按社区业务分组
-- 入驻管理 /settle、供需对接 /market、服务大厅 /service、AI 能力中心 /ai、内容运营 /portal
-- ----------------------------
insert ignore into sys_menu values(1777900000000000001, '入驻管理', 0, 1, 'settle', null, '', 'N', 'Y', 'M', '0', '0', '', 'peoples', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'OPC 入驻审核与主体台账');
insert ignore into sys_menu values(1777900000000000002, '供需对接', 0, 2, 'market', null, '', 'N', 'Y', 'M', '0', '0', '', 'shopping', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '需求审核、承接报名与作品展厅');
insert ignore into sys_menu values(1777900000000000003, '服务大厅', 0, 3, 'service', null, '', 'N', 'Y', 'M', '0', '0', '', 'list', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '服务申请、合作意向与算力申请');
insert ignore into sys_menu values(1777900000000000004, 'AI 能力中心', 0, 4, 'ai', null, '', 'N', 'Y', 'M', '0', '0', '', 'component', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '模型广场、智能体广场、算力超市');

-- 运营监测：驾驶舱大屏（宣讲演示时全屏展示）
insert ignore into sys_menu values(1777900000000000005, '运营监测', 0, 0, 'insight', null, '', 'N', 'Y', 'M', '0', '0', '', 'dashboard', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '运营监测驾驶舱');
insert ignore into sys_menu values(1777900000000000051, '运营驾驶舱', 1777900000000000005, 1, 'cockpit', 'portal/cockpit/index', '', 'N', 'N', 'C', '1', '1', 'portal:stats:query', 'chart', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '全屏大屏（2026-10-18 起停用：visible=1、status=1，需要时改回 0）');

-- 原「门户管理」目录改为内容运营，只保留资讯与活动
update sys_menu set menu_name = '内容运营', order_num = 5, icon = 'documentation', remark = '政策、公告、活动与案例内容' where menu_id = 1777400000000000001;
update sys_menu set menu_name = '资讯与活动', order_num = 1 where menu_id = 1777400000000000011;

update sys_menu set parent_id = 1777900000000000001, order_num = 1, menu_name = '入驻申请', remark = 'OPC 入驻申请审核' where menu_id = 1777400000000000016;
update sys_menu set parent_id = 1777900000000000002, order_num = 1, menu_name = '需求管理', remark = '供需大厅需求发布与审核' where menu_id = 1777400000000000017;
update sys_menu set parent_id = 1777900000000000002, order_num = 2, menu_name = '承接报名', remark = '承接报名与招聘投递处理' where menu_id = 1777400000000000018;
update sys_menu set parent_id = 1777900000000000002, order_num = 3, menu_name = '作品审核', remark = 'OPC 作品展厅审核' where menu_id = 1777400000000000021;
update sys_menu set parent_id = 1777900000000000003, order_num = 1, menu_name = '服务与合作申请', remark = '服务大厅、社区共建、政策辅导与活动报名' where menu_id = 1777400000000000019;
update sys_menu set parent_id = 1777900000000000003, order_num = 2, menu_name = '算力申请', remark = '算力超市申请审核' where menu_id = 1777400000000000015;
update sys_menu set parent_id = 1777900000000000004, order_num = 1, menu_name = '模型广场' where menu_id = 1777400000000000012;
update sys_menu set parent_id = 1777900000000000004, order_num = 2, menu_name = '智能体广场' where menu_id = 1777400000000000013;
update sys_menu set parent_id = 1777900000000000004, order_num = 3, menu_name = '算力超市' where menu_id = 1777400000000000014;

-- 按钮权限的叫法
update sys_menu set menu_name = '需求查询' where menu_id = 1777400000000000161;
update sys_menu set menu_name = '需求新增' where menu_id = 1777400000000000162;
update sys_menu set menu_name = '需求修改' where menu_id = 1777400000000000163;
update sys_menu set menu_name = '需求删除' where menu_id = 1777400000000000164;
update sys_menu set menu_name = '需求审核' where menu_id = 1777400000000000165;
update sys_menu set menu_name = '报名查询' where menu_id = 1777400000000000171;
update sys_menu set menu_name = '报名处理' where menu_id = 1777400000000000172;
update sys_menu set menu_name = '报名删除' where menu_id = 1777400000000000173;
update sys_menu set menu_name = '申请查询' where menu_id = 1777400000000000181;
update sys_menu set menu_name = '申请处理' where menu_id = 1777400000000000182;
update sys_menu set menu_name = '申请删除' where menu_id = 1777400000000000183;

-- 学生认证菜单删除
delete from sys_role_menu where menu_id in (1777400000000000020, 1777400000000000201, 1777400000000000202, 1777400000000000203);
delete from sys_menu where menu_id in (1777400000000000020, 1777400000000000201, 1777400000000000202, 1777400000000000203);

-- 系统菜单排到业务菜单后面；演示用不到的框架菜单先隐藏（改回 visible = '0' 即可恢复）
update sys_menu set order_num = 20 where menu_id = 1761400000000000001;
update sys_menu set order_num = 21 where menu_id = 1761400000000000002;
update sys_menu set visible = '1' where menu_id in (1761400000000000003, 1761400000000000004, 1761400000000000005, 1761400000000011616, 1761400000000011618);

-- ----------------------------
-- 4、品牌：超级管理员昵称、组织名称（RuoYi 自带的作者信息不对外展示）
-- ----------------------------
update sys_user set nick_name = '平台管理员', email = '', phone_number = '' where user_name = 'admin';
update sys_dept set dept_name = 'AIupOPC 社区', leader = null, phone = null, email = null where dept_id = 1761000000000000100;
update sys_dept set dept_name = '运营中心', phone = null, email = null where dept_id = 1761000000000000101;
update sys_dept set dept_name = '服务中心', phone = null, email = null where dept_id = 1761000000000000102;
update sys_dept set dept_name = '社区运营部', phone = null, email = null where dept_id = 1761000000000000103;

-- 门户（pc 客户端）开放短信验证码登录，2026-10-21
update sys_client set grant_type = 'password,sms,social' where client_id = 'e5cd7e4891bf95d1d19206ce24a7b32e';

-- ----------------------------
-- AI 办公专区：办公智能体产品、试用/采购咨询线索、推广渠道与访问点击记录
-- 园区版、校园版共用；可重复执行（建表 if not exists，字典、菜单、示例产品 insert ignore）
-- ----------------------------
SET NAMES utf8mb4;

create table if not exists portal_office_product (
    product_id      bigint(20)    not null                   comment '产品ID',
    name            varchar(100)  not null                   comment '产品名称',
    vendor          varchar(50)   default null               comment '厂商',
    category        char(1)       default '1'                comment '分类（1综合办公 2编程开发 3电商运营 4内容创作 5行业应用）',
    slogan          varchar(200)  default null               comment '一句话介绍',
    description     varchar(2000) default null               comment '产品介绍',
    highlights      varchar(2000) default null               comment '核心能力，一行一条',
    scenarios       varchar(2000) default null               comment '典型场景，一行一条',
    audience        varchar(500)  default null               comment '适合谁用',
    price_note      varchar(500)  default '以厂商官方报价为准'  comment '价格说明',
    trial_enabled   char(1)       default 'Y'                comment '是否可申请试用（Y是 N否）',
    official_url    varchar(500)  default null               comment '官网地址',
    promo_url       varchar(500)  default null               comment '渠道推广链接：门户「了解产品」经平台记录点击后跳转到这里，没填用官网地址',
    tags            varchar(255)  default null               comment '标签，逗号分隔',
    is_recommend    char(1)       default 'N'                comment '是否推荐（Y是 N否）',
    sort            int(4)        default 0                  comment '排序',
    status          char(1)       default '0'                comment '状态（0上架 1下架）',
    create_dept     bigint(20)    default null               comment '创建部门',
    create_by       bigint(20)    default null               comment '创建者',
    create_time     datetime                                 comment '创建时间',
    update_by       bigint(20)    default null               comment '更新者',
    update_time     datetime                                 comment '更新时间',
    remark          varchar(500)  default null               comment '备注',
    primary key (product_id)
) engine=innodb comment = 'AI 办公产品表';

create table if not exists portal_office_lead (
    lead_id         bigint(20)    not null                   comment '线索ID',
    product_id      bigint(20)    default null               comment '产品ID',
    product_name    varchar(100)  default null               comment '产品名称（提交时的快照）',
    lead_type       char(1)       default '1'                comment '咨询类型（1申请试用 2采购咨询）',
    company_name    varchar(100)  not null                   comment '单位名称',
    contact_name    varchar(50)   not null                   comment '联系人',
    contact_phone   varchar(20)   not null                   comment '联系电话',
    seats           int(6)        default null               comment '预计使用人数',
    message         varchar(500)  default null               comment '需求说明',
    ref_code        varchar(32)   default null               comment '推广渠道编码（来自推广链接）',
    source_host     varchar(100)  default null               comment '来源站点（提交时访问的域名）',
    status          char(1)       default '0'                comment '状态（0新线索 1跟进中 2已试用 3已成交 4无效）',
    follow_note     varchar(2000) default null               comment '跟进记录',
    follow_by       bigint(20)    default null               comment '最近跟进人',
    follow_time     datetime      default null               comment '最近跟进时间',
    create_dept     bigint(20)    default null               comment '创建部门',
    create_by       bigint(20)    default null               comment '创建者（提交人）',
    create_time     datetime                                 comment '创建时间',
    update_by       bigint(20)    default null               comment '更新者',
    update_time     datetime                                 comment '更新时间',
    remark          varchar(500)  default null               comment '备注',
    primary key (lead_id),
    key idx_office_lead_create_by (create_by),
    key idx_office_lead_ref (ref_code),
    key idx_office_lead_product (product_id)
) engine=innodb comment = 'AI 办公咨询线索表';

-- 2026-10-25 加来源站点（独立平台 ai.aiupopc.cn 与门户共用线索池）；已建好的表补字段，可重复执行
set @has_source_host := (select count(*) from information_schema.columns
                          where table_schema = database() and table_name = 'portal_office_lead' and column_name = 'source_host');
set @ddl := if(@has_source_host = 0,
               'alter table portal_office_lead add column source_host varchar(100) default null comment ''来源站点（提交时访问的域名）'' after ref_code',
               'select 1');
prepare add_source_host from @ddl;
execute add_source_host;
deallocate prepare add_source_host;

create table if not exists portal_promo_channel (
    channel_id      bigint(20)    not null                   comment '渠道ID',
    code            varchar(32)   not null                   comment '渠道编码（推广链接里的 ref）',
    name            varchar(100)  not null                   comment '渠道名称',
    owner           varchar(50)   default null               comment '推广人 / 负责人',
    contact         varchar(50)   default null               comment '联系方式',
    status          char(1)       default '0'                comment '状态（0正常 1停用）',
    create_dept     bigint(20)    default null               comment '创建部门',
    create_by       bigint(20)    default null               comment '创建者',
    create_time     datetime                                 comment '创建时间',
    update_by       bigint(20)    default null               comment '更新者',
    update_time     datetime                                 comment '更新时间',
    remark          varchar(500)  default null               comment '备注',
    primary key (channel_id),
    unique key uk_promo_channel_code (code)
) engine=innodb comment = '推广渠道表';

create table if not exists portal_promo_event (
    event_id        bigint(20)    not null                   comment '记录ID',
    event_type      varchar(10)   not null                   comment '类型（visit 经推广链接访问，click 点击了解产品）',
    ref_code        varchar(32)   default null               comment '推广渠道编码',
    product_id      bigint(20)    default null               comment '产品ID（click 时）',
    user_id         bigint(20)    default null               comment '已登录时的用户ID',
    visitor         varchar(32)   default null               comment '访客标识（IP 与浏览器信息的摘要，不存原始 IP），用于去重',
    page            varchar(255)  default null               comment '访问页面',
    create_time     datetime      not null                   comment '时间',
    primary key (event_id),
    key idx_promo_event_ref (ref_code, event_type),
    key idx_promo_event_product (product_id, event_type),
    key idx_promo_event_time (create_time)
) engine=innodb comment = '推广访问与点击记录';

-- 字典
insert ignore into sys_dict_type values(1778010000000000001, 'AI 办公产品分类', 'portal_office_category', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'AI 办公专区产品分类');
insert ignore into sys_dict_type values(1778010000000000002, 'AI 办公咨询类型', 'portal_office_lead_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '申请试用 / 采购咨询');
insert ignore into sys_dict_type values(1778010000000000003, 'AI 办公线索状态', 'portal_office_lead_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '咨询线索跟进状态');

insert ignore into sys_dict_data values(1778020000000000001, 1, '综合办公', '1', 'portal_office_category', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1778020000000000002, 2, '编程开发', '2', 'portal_office_category', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1778020000000000003, 3, '电商运营', '3', 'portal_office_category', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1778020000000000004, 4, '内容创作', '4', 'portal_office_category', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1778020000000000005, 5, '行业应用', '5', 'portal_office_category', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1778020000000000011, 1, '申请试用', '1', 'portal_office_lead_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1778020000000000012, 2, '采购咨询', '2', 'portal_office_lead_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1778020000000000021, 1, '新线索', '0', 'portal_office_lead_status', '', 'danger', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1778020000000000022, 2, '跟进中', '1', 'portal_office_lead_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1778020000000000023, 3, '已试用', '2', 'portal_office_lead_status', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1778020000000000024, 4, '已成交', '3', 'portal_office_lead_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1778020000000000025, 5, '无效', '4', 'portal_office_lead_status', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- 后台菜单：AI 办公（产品管理、咨询线索、推广渠道）
insert ignore into sys_menu values(1778000000000000001, 'AI 办公', 0, 4, 'office', null, '', 'N', 'Y', 'M', '0', '0', '', 'skill', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'AI 办公专区：产品、咨询线索与推广渠道');
insert ignore into sys_menu values(1778000000000000011, '产品管理', 1778000000000000001, 1, 'officeProduct', 'portal/officeProduct/index', '', 'N', 'Y', 'C', '0', '0', 'portal:officeProduct:list', 'shopping', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'AI 办公产品上架与渠道链接');
insert ignore into sys_menu values(1778000000000000012, '咨询线索', 1778000000000000001, 2, 'officeLead', 'portal/officeLead/index', '', 'N', 'Y', 'C', '0', '0', 'portal:officeLead:list', 'form', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '试用与采购咨询线索池');
insert ignore into sys_menu values(1778000000000000013, '推广渠道', 1778000000000000001, 3, 'promoChannel', 'portal/promoChannel/index', '', 'N', 'Y', 'C', '0', '0', 'portal:promoChannel:list', 'link', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '推广链接与效果统计');
insert ignore into sys_menu values(1778000000000000101, '产品查询', 1778000000000000011, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:officeProduct:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1778000000000000102, '产品新增', 1778000000000000011, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:officeProduct:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1778000000000000103, '产品修改', 1778000000000000011, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:officeProduct:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1778000000000000104, '产品删除', 1778000000000000011, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:officeProduct:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1778000000000000111, '线索查询', 1778000000000000012, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:officeLead:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1778000000000000112, '线索跟进', 1778000000000000012, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:officeLead:follow', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1778000000000000113, '线索删除', 1778000000000000012, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:officeLead:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1778000000000000121, '渠道查询', 1778000000000000013, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:promoChannel:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1778000000000000122, '渠道新增', 1778000000000000013, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:promoChannel:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1778000000000000123, '渠道修改', 1778000000000000013, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:promoChannel:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1778000000000000124, '渠道删除', 1778000000000000013, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:promoChannel:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- 产品目录不放在这里（这个文件每次部署都会执行，放种子数据会把后台删掉的产品加回来）；
-- 首批产品见 platform/ai/office-products-aliyun.sql（公共 AI 平台的库初始化时执行一次）

-- ----------------------------
-- 兑换码充值（2026-10-25）：运营后台批量生成兑换码（线下收款 / 对公采购 / 活动发放），
-- 用户在个人中心输入兑换码，金额按 Token 超市的人民币汇率换算成额度，充进自己的 Token 账号
-- ----------------------------
create table if not exists portal_redeem_code (
    code_id         bigint(20)    not null                   comment '兑换码ID',
    code            varchar(32)   not null                   comment '兑换码（XXXX-XXXX-XXXX-XXXX）',
    batch_no        varchar(32)   not null                   comment '批次号（同一次生成的一批）',
    batch_name      varchar(100)  not null                   comment '批次名称，如「10 月对公采购-某公司」',
    amount          decimal(10,2) not null                   comment '面值（元）',
    status          char(1)       default '0'                comment '状态（0未使用 1已使用 2已作废）',
    expire_time     datetime      default null               comment '兑换截止时间，空为不限',
    used_by         bigint(20)    default null               comment '兑换用户',
    used_time       datetime      default null               comment '兑换时间',
    used_quota      bigint(20)    default null               comment '充进 Token 账号的额度（500000 = 1 美元）',
    create_dept     bigint(20)    default null               comment '创建部门',
    create_by       bigint(20)    default null               comment '创建者',
    create_time     datetime                                 comment '创建时间',
    update_by       bigint(20)    default null               comment '更新者',
    update_time     datetime                                 comment '更新时间',
    remark          varchar(500)  default null               comment '客户备注（交付企业客户时可见，如合同号、客户名；同一次生成写入同一备注）',
    primary key (code_id),
    unique key uk_redeem_code (code),
    key idx_redeem_batch (batch_no),
    key idx_redeem_used_by (used_by)
) engine=innodb comment = '兑换码表';

insert ignore into sys_dict_type values(1778010000000000004, '兑换码状态', 'portal_redeem_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '兑换码使用状态');
insert ignore into sys_dict_data values(1778020000000000031, 1, '未使用', '0', 'portal_redeem_status', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1778020000000000032, 2, '已使用', '1', 'portal_redeem_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1778020000000000033, 3, '已作废', '2', 'portal_redeem_status', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- 菜单目录改名：除了 AI 办公，还管兑换码充值
update sys_menu set menu_name = 'AI 办公与充值', remark = 'AI 办公产品、咨询线索、推广渠道与兑换码' where menu_id = 1778000000000000001;
insert ignore into sys_menu values(1778000000000000014, '兑换码', 1778000000000000001, 4, 'redeemCode', 'portal/redeemCode/index', '', 'N', 'Y', 'C', '0', '0', 'portal:redeemCode:list', 'money', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Token 充值兑换码生成与核销');
insert ignore into sys_menu values(1778000000000000131, '兑换码查询', 1778000000000000014, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:redeemCode:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1778000000000000132, '兑换码生成', 1778000000000000014, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:redeemCode:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1778000000000000133, '兑换码作废', 1778000000000000014, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:redeemCode:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1778000000000000134, '兑换码删除', 1778000000000000014, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:redeemCode:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- 2026-10-25 公共 AI 平台：园区版、校园版门户的咨询线索和兑换码交给平台统一管理（门户后端经平台内部接口转过来），
-- 平台库记下来自哪个版本的哪个用户。三个库结构保持一致；已建好的表补字段，可重复执行
-- ----------------------------
set @ddl := if((select count(*) from information_schema.columns
                where table_schema = database() and table_name = 'portal_office_lead' and column_name = 'ext_source') = 0,
               'alter table portal_office_lead
                  add column ext_source varchar(16) default null comment ''来源版本（park 园区版 / edu 校园版，空为平台自己的用户）'' after source_host,
                  add column ext_user_id bigint(20) default null comment ''来源版本里的用户ID'' after ext_source,
                  add key idx_office_lead_ext (ext_source, ext_user_id)',
               'select 1');
prepare add_lead_ext from @ddl;
execute add_lead_ext;
deallocate prepare add_lead_ext;

set @ddl := if((select count(*) from information_schema.columns
                where table_schema = database() and table_name = 'portal_redeem_code' and column_name = 'used_source') = 0,
               'alter table portal_redeem_code
                  add column used_source varchar(16) default null comment ''兑换用户来自的版本（park / edu，此时 used_by 是该版本的用户ID；空为本平台用户）'' after used_by,
                  add column used_name varchar(64) default null comment ''其他版本用户的账号名称快照'' after used_source',
               'select 1');
prepare add_redeem_source from @ddl;
execute add_redeem_source;
deallocate prepare add_redeem_source;

-- 2026-11-06 客户备注：沿用 remark，不新增列。已建表只在注释还不是「客户备注」时改注释
set @ddl := if((select column_comment from information_schema.columns
                where table_schema = database() and table_name = 'portal_redeem_code' and column_name = 'remark')
               = '客户备注（交付企业客户时可见，如合同号、客户名；同一次生成写入同一备注）',
               'select 1',
               'alter table portal_redeem_code modify column remark varchar(500) default null comment ''客户备注（交付企业客户时可见，如合同号、客户名；同一次生成写入同一备注）''');
prepare fix_redeem_remark from @ddl;
execute fix_redeem_remark;
deallocate prepare fix_redeem_remark;

-- 批次导出权限。已有兑换码菜单的角色一并授上；超管 *:*:* 不依赖这条
insert ignore into sys_menu values(1778000000000000135, '兑换码导出', 1778000000000000014, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:redeemCode:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '按批次导出全部状态的兑换码 CSV');
insert ignore into sys_role_menu (role_id, menu_id)
select role_id, 1778000000000000135 from sys_role_menu where menu_id = 1778000000000000014;

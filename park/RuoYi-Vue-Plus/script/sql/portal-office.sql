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

-- 首批产品：只写公开、可核实的信息，不放厂商 logo；价格以厂商官方为准，渠道链接拿到授权后在后台填
insert ignore into portal_office_product (product_id, name, vendor, category, slogan, description, highlights, scenarios, audience, price_note, trial_enabled, tags, is_recommend, sort, status, create_dept, create_by, create_time, remark) values
(1778030000000000001, '千问办公', '阿里巴巴', '1',
 '一站式 AI Agent 办公平台：交代任务，交付成果',
 '千问办公是阿里推出的 AI Agent 办公平台，把写文档、做表格、整理资料、处理日常事务等工作交给智能体完成并交付成果。已接入钉钉、飞书、企业微信等办公工具，并推出面向电商商家的电商版。',
 '用自然语言交代任务，智能体自动拆解执行并交付文档、表格等成果\n可接入钉钉、飞书、企业微信等常用办公工具\n电商版对接常用电商经营工具，覆盖商品、营销、数据分析等环节\n企业版按席位与积分包采购，支持统一管理',
 '公文、方案、周报等文档写作与润色\n表格整理、数据汇总与分析\n电商商品上新、营销文案与经营数据复盘\n会议纪要与资料整理',
 '园区企业、电商商家、一人公司与小微团队', '以厂商官方报价为准，可咨询企业版席位与积分包方案', 'Y', 'Agent,文档,表格,电商', 'Y', 1, '0',
 1761000000000000103, 1761100000000000001, sysdate(), '首批产品'),
(1778030000000000002, 'WorkBuddy', '腾讯云', '1',
 '企业效率智能体：把重复性工作交给 AI 助手',
 'WorkBuddy 是腾讯云推出的企业效率智能体产品，面向企业日常办公与业务流程，帮助团队把信息检索、内容生成、流程处理等重复性工作交给 AI 完成。企业版按人数订阅。',
 '面向企业办公场景的效率智能体\n覆盖信息检索、内容生成、流程处理等日常工作\n企业版提供统一管理与权限控制\n可结合企业知识与业务系统落地',
 '日常办公事务与资料处理\n团队知识检索与问答\n营销与运营内容生成\n业务流程中的重复性环节自动化',
 '园区企业、中小企业团队、OPC 创业团队', '以厂商官方报价为准，企业版按人数订阅', 'Y', '智能体,企业版,效率', 'Y', 2, '0',
 1761000000000000103, 1761100000000000001, sysdate(), '首批产品'),
(1778030000000000003, '豆包企业版', '字节跳动', '1',
 '与飞书深度融合的企业 AI 助手（内测中）',
 '豆包企业版是字节跳动面向企业的 AI 助手，与飞书深度融合，目前在部分飞书客户中内测。可先登记意向，开放后第一时间协助开通与培训。',
 '与飞书办公协同深度融合\n面向企业的知识问答、写作与分析\n企业级管理与数据安全能力\n目前内测中，开放后可协助开通',
 '飞书协同办公与知识管理\n文档写作、总结与翻译\n数据分析与汇报\n团队日常问答',
 '已使用飞书的企业与团队', '内测中，开放后以厂商官方报价为准', 'Y', '飞书,企业助手,内测', 'N', 3, '0',
 1761000000000000103, 1761100000000000001, sysdate(), '首批产品');

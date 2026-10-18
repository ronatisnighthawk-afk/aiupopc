-- ----------------------------
-- 雄安数字技术人才OPC就业创业一站式平台：OPC 入驻申请、岗位与投递、合作申请
-- 在 portal.sql 之后执行；可重复执行：建表用 if not exists，数据用 insert ignore
-- ----------------------------
SET NAMES utf8mb4;

-- ----------------------------
-- 1、OPC 入驻申请表
-- ----------------------------
create table if not exists portal_opc_apply (
    apply_id          bigint(20)      not null                   comment '申请ID',
    applicant_name    varchar(50)     not null                   comment '申请人',
    contact_phone     varchar(20)     not null                   comment '联系电话',
    email             varchar(100)    default null               comment '电子邮箱',
    entity_type       char(1)         default '1'                comment '主体类型（1自然人创业者 2一人有限责任公司 3个体工商户 4微型企业）',
    company_name      varchar(100)    default null               comment '企业名称',
    credit_code       varchar(30)     default null               comment '统一社会信用代码',
    industry          char(1)         default '1'                comment '产业方向（1人工智能应用开发 2大模型应用 3数字文创 4工业设计 5跨境电商及现代商贸 6硬科技服务 9其他）',
    settle_type       char(1)         default '1'                comment '入驻形式（1线下工位入驻 2集群注册入驻）',
    team_size         int(4)          default 1                  comment '团队人数',
    project_name      varchar(100)    not null                   comment '项目名称',
    project_intro     varchar(2000)   default null               comment '项目简介',
    service_needs     varchar(255)    default null               comment '需要的服务，逗号分隔',
    status            char(1)         default '0'                comment '状态（0待审核 1已通过 2已驳回 3已取消）',
    audit_remark      varchar(500)    default null               comment '审核意见',
    audit_by          bigint(20)      default null               comment '审核人',
    audit_time        datetime        default null               comment '审核时间',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者（申请人）',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (apply_id),
    key idx_portal_opc_apply_create_by (create_by)
) engine=innodb comment = 'OPC入驻申请表';

-- ----------------------------
-- 2、门户岗位表（全职、实习与项目订单）
-- ----------------------------
create table if not exists portal_job (
    job_id            bigint(20)      not null                   comment '岗位ID',
    title             varchar(100)    not null                   comment '岗位名称',
    company           varchar(100)    not null                   comment '企业名称',
    city              varchar(50)     default '雄安新区'          comment '工作地点',
    job_type          char(1)         default '1'                comment '岗位类型（1全职 2实习 3项目订单）',
    category          char(1)         default '1'                comment '岗位方向（1技术研发 2人工智能 3产品设计 4运营市场 5综合行政 9其他）',
    salary            varchar(50)     default null               comment '薪资待遇',
    education         varchar(20)     default null               comment '学历要求',
    experience        varchar(20)     default null               comment '经验要求',
    headcount         int(4)          default null               comment '需求人数',
    tags              varchar(255)    default null               comment '标签，逗号分隔',
    description       longtext                                   comment '岗位描述',
    is_recommend      char(1)         default 'N'                comment '是否推荐（Y是 N否）',
    sort              int(4)          default 0                  comment '排序',
    publish_time      datetime        default null               comment '发布时间',
    view_count        int(11)         default 0                  comment '浏览量',
    status            char(1)         default '0'                comment '状态（0上架 1下架）',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (job_id)
) engine=innodb comment = '门户岗位表';

-- ----------------------------
-- 3、岗位投递表
-- ----------------------------
create table if not exists portal_job_apply (
    apply_id          bigint(20)      not null                   comment '投递ID',
    job_id            bigint(20)      not null                   comment '岗位ID',
    job_title         varchar(100)    default null               comment '岗位名称（投递时的快照）',
    company           varchar(100)    default null               comment '企业名称（投递时的快照）',
    name              varchar(50)     not null                   comment '姓名',
    phone             varchar(20)     not null                   comment '手机号',
    email             varchar(100)    default null               comment '电子邮箱',
    education         varchar(20)     default null               comment '学历',
    school            varchar(100)    default null               comment '毕业院校',
    major             varchar(100)    default null               comment '专业',
    graduation_year   varchar(10)     default null               comment '毕业年份',
    self_intro        varchar(1000)   default null               comment '个人简介',
    resume_url        varchar(500)    default null               comment '简历链接',
    status            char(1)         default '0'                comment '状态（0已投递 1通过初筛 2暂不合适 3已撤回）',
    audit_remark      varchar(500)    default null               comment '反馈意见',
    audit_by          bigint(20)      default null               comment '处理人',
    audit_time        datetime        default null               comment '处理时间',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者（投递人）',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (apply_id),
    key idx_portal_job_apply_job (job_id),
    key idx_portal_job_apply_create_by (create_by)
) engine=innodb comment = '岗位投递表';

-- ----------------------------
-- 4、合作申请表
-- ----------------------------
create table if not exists portal_cooperation_apply (
    apply_id          bigint(20)      not null                   comment '申请ID',
    coop_type         char(1)         default '1'                comment '合作类型（1算力合作 2模型合作 3智能体/应用入驻 4场景与项目订单 5校企人才共育 6投融资合作 7需求与帮助 9其他）',
    org_name          varchar(100)    not null                   comment '单位名称',
    contact_name      varchar(50)     not null                   comment '联系人',
    contact_phone     varchar(20)     not null                   comment '联系电话',
    email             varchar(100)    default null               comment '电子邮箱',
    content           varchar(2000)   default null               comment '合作内容 / 需求描述',
    status            char(1)         default '0'                comment '状态（0待对接 1已对接 2已关闭 3已取消）',
    audit_remark      varchar(500)    default null               comment '处理意见',
    audit_by          bigint(20)      default null               comment '处理人',
    audit_time        datetime        default null               comment '处理时间',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者（申请人）',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (apply_id),
    key idx_portal_coop_apply_create_by (create_by)
) engine=innodb comment = '合作申请表';

-- ----------------------------
-- 字典
-- ----------------------------
insert ignore into sys_dict_type values(1777500000000000010, 'OPC主体类型', 'portal_opc_entity_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'OPC入驻申请主体类型');
insert ignore into sys_dict_type values(1777500000000000011, 'OPC产业方向', 'portal_opc_industry', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'OPC孵化社区六大产业方向');
insert ignore into sys_dict_type values(1777500000000000012, 'OPC入驻形式', 'portal_opc_settle_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'OPC入驻形式');
insert ignore into sys_dict_type values(1777500000000000013, '岗位类型', 'portal_job_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '全职、实习与项目订单');
insert ignore into sys_dict_type values(1777500000000000014, '岗位方向', 'portal_job_category', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '岗位方向');
insert ignore into sys_dict_type values(1777500000000000015, '合作类型', 'portal_coop_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '合作中心合作类型');
insert ignore into sys_dict_type values(1777500000000000016, '投递状态', 'portal_job_apply_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '岗位投递处理状态');
insert ignore into sys_dict_type values(1777500000000000017, '合作申请状态', 'portal_coop_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '合作申请处理状态');

update sys_dict_data set dict_label = '基地动态' where dict_code = 1777600000000000011;
update sys_dict_data set dict_label = '政策解读' where dict_code = 1777600000000000012;
update sys_dict_data set dict_label = '行业观察' where dict_code = 1777600000000000013;
insert ignore into sys_dict_data values(1777600000000000014, 4, '活动通知', '4', 'portal_news_category', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert ignore into sys_dict_data values(1777600000000000091, 1, '自然人创业者', '1', 'portal_opc_entity_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000092, 2, '一人有限责任公司', '2', 'portal_opc_entity_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000093, 3, '个体工商户', '3', 'portal_opc_entity_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000094, 4, '微型企业', '4', 'portal_opc_entity_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert ignore into sys_dict_data values(1777600000000000101, 1, '人工智能应用开发', '1', 'portal_opc_industry', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000102, 2, '大模型应用', '2', 'portal_opc_industry', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000103, 3, '数字文创', '3', 'portal_opc_industry', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000104, 4, '工业设计', '4', 'portal_opc_industry', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000105, 5, '跨境电商及现代商贸', '5', 'portal_opc_industry', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000106, 6, '硬科技服务', '6', 'portal_opc_industry', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000107, 9, '其他', '9', 'portal_opc_industry', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert ignore into sys_dict_data values(1777600000000000111, 1, '线下工位入驻', '1', 'portal_opc_settle_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000112, 2, '集群注册入驻', '2', 'portal_opc_settle_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert ignore into sys_dict_data values(1777600000000000121, 1, '全职', '1', 'portal_job_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000122, 2, '实习', '2', 'portal_job_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000123, 3, '项目订单', '3', 'portal_job_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert ignore into sys_dict_data values(1777600000000000131, 1, '技术研发', '1', 'portal_job_category', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000132, 2, '人工智能', '2', 'portal_job_category', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000133, 3, '产品设计', '3', 'portal_job_category', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000134, 4, '运营市场', '4', 'portal_job_category', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000135, 5, '综合行政', '5', 'portal_job_category', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000136, 9, '其他', '9', 'portal_job_category', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert ignore into sys_dict_data values(1777600000000000141, 1, '算力合作', '1', 'portal_coop_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000142, 2, '模型合作', '2', 'portal_coop_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000143, 3, '智能体/应用入驻', '3', 'portal_coop_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000144, 4, '场景与项目订单', '4', 'portal_coop_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000145, 5, '校企人才共育', '5', 'portal_coop_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000146, 6, '投融资合作', '6', 'portal_coop_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000147, 7, '需求与帮助', '7', 'portal_coop_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000148, 9, '其他', '9', 'portal_coop_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert ignore into sys_dict_data values(1777600000000000151, 1, '已投递', '0', 'portal_job_apply_status', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000152, 2, '通过初筛', '1', 'portal_job_apply_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000153, 3, '暂不合适', '2', 'portal_job_apply_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000154, 4, '已撤回', '3', 'portal_job_apply_status', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert ignore into sys_dict_data values(1777600000000000161, 1, '待对接', '0', 'portal_coop_status', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000162, 2, '已对接', '1', 'portal_coop_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000163, 3, '已关闭', '2', 'portal_coop_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000164, 4, '已取消', '3', 'portal_coop_status', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- 菜单：平台运营（沿用门户管理目录）
-- ----------------------------
update sys_menu set menu_name = '平台运营' where menu_id = 1777400000000000001;
update sys_menu set menu_name = '模型超市' where menu_id = 1777400000000000012;
update sys_menu set menu_name = '算力超市' where menu_id = 1777400000000000014;

insert ignore into sys_menu values(1777400000000000016, 'OPC入驻申请', 1777400000000000001, 6, 'opcApply', 'portal/opcApply/index', '', 'N', 'Y', 'C', '0', '0', 'portal:opcApply:list', 'peoples', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'OPC入驻申请审核菜单');
insert ignore into sys_menu values(1777400000000000017, '岗位与订单', 1777400000000000001, 7, 'job', 'portal/job/index', '', 'N', 'Y', 'C', '0', '0', 'portal:job:list', 'job', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '岗位与项目订单菜单');
insert ignore into sys_menu values(1777400000000000018, '岗位投递', 1777400000000000001, 8, 'jobApply', 'portal/jobApply/index', '', 'N', 'Y', 'C', '0', '0', 'portal:jobApply:list', 'post', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '岗位投递处理菜单');
insert ignore into sys_menu values(1777400000000000019, '合作申请', 1777400000000000001, 9, 'cooperationApply', 'portal/cooperationApply/index', '', 'N', 'Y', 'C', '0', '0', 'portal:cooperationApply:list', 'link', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '合作申请处理菜单');

insert ignore into sys_menu values(1777400000000000151, '入驻申请查询', 1777400000000000016, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:opcApply:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000152, '入驻申请审核', 1777400000000000016, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:opcApply:audit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000153, '入驻申请删除', 1777400000000000016, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:opcApply:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000161, '岗位查询', 1777400000000000017, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:job:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000162, '岗位新增', 1777400000000000017, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:job:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000163, '岗位修改', 1777400000000000017, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:job:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000164, '岗位删除', 1777400000000000017, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:job:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000171, '投递查询', 1777400000000000018, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:jobApply:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000172, '投递处理', 1777400000000000018, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:jobApply:audit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000173, '投递删除', 1777400000000000018, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:jobApply:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000181, '合作申请查询', 1777400000000000019, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:cooperationApply:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000182, '合作申请处理', 1777400000000000019, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:cooperationApply:audit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000183, '合作申请删除', 1777400000000000019, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:cooperationApply:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- 示例数据（可在管理后台修改或删除）
-- ----------------------------

-- 旧版门户的通用示例资讯下架，换成雄安平台相关内容
update portal_news set status = '1' where news_id in (1777700000000000001, 1777700000000000002, 1777700000000000003) and remark = '示例数据';

insert ignore into portal_news (news_id, title, category, summary, content, source, is_top, publish_time, view_count, status, create_dept, create_by, create_time, remark) values
(1777700000000000011, '雄安数字技术人才OPC就业创业一站式平台上线运行', '1', '平台面向数字技术人才与 OPC 超级个体，提供 OPC 入驻、就业实习、合作对接，以及模型超市、算力超市、智能体广场等服务。', '<p>雄安数字技术人才 OPC 就业创业一站式平台正式上线运行。平台由雄安数字技术人才实训基地运营，面向数字技术人才、OPC 创业者、合作企业与高校提供一站式服务。</p><p><b>主要功能</b></p><ul><li><b>OPC 创业孵化：</b>在线申请入驻孵化社区，支持线下工位入驻与集群注册入驻；</li><li><b>就业服务：</b>发布全职、实习岗位与 OPC 项目订单，在线投递、进度可查；</li><li><b>合作中心：</b>算力、模型、场景订单、校企共育与投融资合作意向在线提交；</li><li><b>产品中心：</b>模型超市、算力超市、智能体广场与开发者中心，一个账号统一调用。</li></ul><p>欢迎注册体验，如有问题可在合作中心提交「需求与帮助」。</p>', '基地运营', 'Y', sysdate(), 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据'),
(1777700000000000012, '解读：雄安新区OPC孵化社区认定条件与申报流程', '2', '雄安新区组织开展 2026 年第一批 OPC 孵化社区集中认定，从专业服务、场地设施、公共服务、生活配套四方面明确申报条件。', '<p>为加快培育人工智能 OPC 创新生态，雄安新区工信科技数据局组织开展雄安新区 2026 年第一批 OPC 孵化社区集中认定工作，认定以“常态化申报、分批认定”方式实施。</p><p><b>一、申报条件</b></p><ol><li><b>专业服务：</b>具备接入普惠算力、高质量数据集、主流开发工具与模型应用等能力，配备 AIGC 工作站、算力终端等智能硬件，为入驻 OPC 提供算力管理、大模型调用、AI 工具栈、API 接口等支持；</li><li><b>场地设施：</b>核心办公面积不少于 2000 平方米，入孵人工智能应用开发、大模型应用、数字文创、工业设计、跨境电商、硬科技服务等方向 OPC 不少于 20 家，提供集体注册、拎包入住、设施共享、集成服务等便利；</li><li><b>公共服务：</b>整合或引入中试平台、概念验证中心及各类科技服务，免费提供设立登记、公章刻制、财务代账、税务申报、法律咨询及专利申报等服务；</li><li><b>生活配套：</b>周边或内部具备人才公寓、餐饮、商务等设施，构建 15 分钟办公生活圈。</li></ol><p><b>二、申报与评审流程</b></p><p>申报单位通过雄安新区产业互联网平台线上申报并报送纸质材料，经县级初审推荐、形式审查、专家评审、现场考察（随机抽查不低于 30%）后公示，公示无异议的授予“雄安新区 OPC 孵化社区”资质。</p><p>具体要求以主管部门发布的正式通知为准。</p>', '基地运营', 'N', sysdate(), 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据'),
(1777700000000000013, '《入驻管理制度（试行）》发布：四步入驻、拎包开工', '1', '明确入驻条件、两种入驻形式、“四步入驻”流程与八类孵化服务，材料齐全最快 3—5 个工作日完成入驻与注册。', '<p>《雄安数字技术人才实训基地与 OPC 就业创业基地入驻管理制度（试行）》正式发布。基地位于雄安新区容西片区高技能人才实训大楼 5、6 层，设 OPC 工位 90 个，面向 AI 驱动的一人公司、超级个体及微型创业团队提供创新创业服务。</p><p><b>入驻条件：</b>自然人创业者或一人有限公司、个体工商户、微型企业；团队一般不超过 10 人；主营 AI 应用开发、大模型应用、数字文创、工业设计、跨境电商及现代商贸、硬科技服务等方向；遵守法律法规、AI 伦理规范与数据安全要求。</p><p><b>入驻形式：</b>线下工位入驻、集群注册入驻（支持“一址多照”）。</p><p><b>四步入驻：</b>提交申请 → 评审通过（1—3 个工作日）→ 签约落位 → 注册办公，材料齐全最快 3—5 个工作日完成入驻与注册。</p><p>即日起可通过平台「OPC 创业」栏目在线提交入驻申请。</p>', '基地运营', 'N', sysdate(), 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据'),
(1777700000000000014, '什么是OPC？读懂AI时代的“一人公司”', '3', '大模型与智能体让一个人也能完成设计、研发、生产、运营全流程，OPC 正在成为数字技术人才就业创业的新形态。', '<p>OPC（One Person Company，一人公司）是指依托个人或微型团队（一般 10 人以下）的专业能力，运用大模型、AI 编程、智能体等工具，独立完成设计、研发、生产、运营全流程的科技型创业主体。</p><p>随着大模型技术快速成熟，人工智能应用开发、数字文创、跨境电商等领域的创业门槛显著降低，“超级个体”成为新的就业创业形态。但个体创业者也普遍面临算力成本高、模型接入难、订单来源不稳、财税法务知识欠缺等瓶颈。</p><p>OPC 孵化社区通过普惠算力与 Token 优惠、大模型聚合平台、真实项目订单引入、开办代办与财税法务等全要素服务，帮助创业者降低创业成本、打通订单链路、加速个体成长。</p>', '基地运营', 'N', sysdate(), 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据');

insert ignore into portal_job (job_id, title, company, city, job_type, category, salary, education, experience, headcount, tags, description, is_recommend, sort, publish_time, view_count, status, create_dept, create_by, create_time, remark) values
(1777740000000000001, 'AI应用开发工程师（大模型 / 智能体方向）', '雄安某数字科技企业（示例）', '雄安新区', '1', '2', '10-18K', '本科', '1-3年', 3, '大模型,智能体,Python', '<p><b>岗位职责</b></p><ol><li>基于大模型聚合平台开发 AI 应用与智能体，完成需求分析、提示词设计与工作流编排；</li><li>对接企业业务系统，完成接口联调与交付上线；</li><li>跟踪模型效果并持续优化。</li></ol><p><b>任职要求</b></p><ol><li>计算机相关专业本科及以上；</li><li>熟悉 Python，了解 RAG、Agent、Dify 等工具者优先；</li><li>具备良好的沟通与学习能力。</li></ol>', 'Y', 1, sysdate(), 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，可在后台修改或删除'),
(1777740000000000002, '模型部署与推理优化工程师（FDE 方向）', '合作企业（示例）', '雄安新区', '1', '2', '12-20K', '本科', '1-3年', 2, '模型部署,推理加速,国产算力', '<p><b>岗位职责</b></p><ol><li>负责大模型与视觉模型的转换、量化、推理加速与服务化部署；</li><li>完成国产算力平台适配与性能测试；</li><li>配合项目组完成客户现场交付。</li></ol><p><b>任职要求</b></p><ol><li>熟悉 PyTorch、ONNX，了解 TensorRT 或昇腾 CANN；</li><li>熟悉 Docker 与 Linux 运维；</li><li>有智算中心或边缘部署经验者优先。</li></ol>', 'Y', 2, sysdate(), 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，可在后台修改或删除'),
(1777740000000000003, '鸿蒙应用开发工程师', '雄安某智慧城市企业（示例）', '雄安新区', '1', '1', '8-15K', '本科', '经验不限', 3, 'ArkTS,ArkUI,鸿蒙', '<p><b>岗位职责</b></p><ol><li>负责鸿蒙原生应用与元服务开发；</li><li>参与智慧园区、政务服务等场景的多端协同功能开发；</li><li>配合完成测试、性能优化与应用上架。</li></ol><p><b>任职要求</b></p><ol><li>熟悉 ArkTS、ArkUI 与 Stage 模型；</li><li>有鸿蒙开发认证或实训项目经历者优先。</li></ol>', 'Y', 3, sysdate(), 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，可在后台修改或删除'),
(1777740000000000004, '综合行政实习生（实习直通车）', '雄安某国有企业（示例）', '雄安新区', '2', '5', '实习补贴面议', '本科', '在校生', 10, '公文写作,会务组织,AI办公', '<p><b>实习内容</b></p><ol><li>参与公文写作、会议组织与综合事务协调；</li><li>使用 AI 工具辅助材料撰写与资料整理；</li><li>完成岗位带教安排的其他工作。</li></ol><p><b>招募对象</b></p><p>文学、法学、经济学、管理学等相关专业的大四本科生及研究生，经集训考核选拔后直通实习岗位。</p>', 'Y', 4, sysdate(), 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，可在后台修改或删除'),
(1777740000000000005, '数据标注与AI训练师', '合作企业（示例）', '雄安新区', '1', '2', '5-8K', '大专', '经验不限', 8, '数据标注,AI训练', '<p><b>岗位职责</b></p><ol><li>按标准完成文本、图像等数据的标注与质检；</li><li>参与大模型语料整理与效果评测。</li></ol><p><b>任职要求</b></p><ol><li>大专及以上学历，细心耐心；</li><li>熟练使用办公软件，有标注经验者优先。</li></ol>', 'N', 5, sysdate(), 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，可在后台修改或删除'),
(1777740000000000006, '智慧园区项目实施工程师', '雄安某数字科技企业（示例）', '雄安新区', '1', '1', '7-12K', '大专', '1-3年', 2, '项目实施,物联网', '<p><b>岗位职责</b></p><ol><li>负责智慧园区系统的现场部署、调试与培训；</li><li>对接客户需求，跟踪问题直至闭环。</li></ol><p><b>任职要求</b></p><ol><li>熟悉网络与服务器基础知识；</li><li>具备良好的沟通协调能力，能适应现场工作。</li></ol>', 'N', 6, sysdate(), 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，可在后台修改或删除'),
(1777740000000000007, '项目订单：企业宣传短视频 AIGC 制作', '平台引入订单（示例）', '线上交付', '3', '4', '按项目结算', '不限', '有 AIGC 作品', 1, 'AIGC,数字人,短视频', '<p><b>订单内容</b></p><p>为企业制作 3 条 60 秒以内的宣传短视频，包含脚本撰写、AIGC 画面生成、数字人口播与剪辑包装。</p><p><b>交付与结算</b></p><ol><li>交付周期约 2 周，按节点提交样片确认；</li><li>验收通过后按约结算，费用以订单协议为准。</li></ol><p><b>承接要求</b></p><p>优先入驻 OPC 或个人创作者，请在申请中附上相关作品链接。</p>', 'Y', 7, sysdate(), 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，可在后台修改或删除'),
(1777740000000000008, '项目订单：政务知识库智能问答助手搭建', '平台引入订单（示例）', '雄安新区', '3', '2', '按项目结算', '不限', '有智能体项目经验', 1, 'RAG,知识库,智能体', '<p><b>订单内容</b></p><p>基于政策文件与办事指南搭建知识库智能问答助手，支持多轮问答与原文引用，部署到平台智能体广场。</p><p><b>交付与结算</b></p><ol><li>交付周期约 3 周，包含知识库整理、效果调优与使用说明；</li><li>验收通过后按约结算，费用以订单协议为准。</li></ol><p><b>承接要求</b></p><p>熟悉 RAG 与 Dify 等工具，优先入驻 OPC 团队。</p>', 'N', 8, sysdate(), 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，可在后台修改或删除');

insert ignore into portal_compute (compute_id, name, gpu_model, gpu_count, gpu_memory, cpu, memory, storage, deploy_type, is_domestic, price, price_unit, min_term, stock_status, tags, description, is_recommend, sort, status, create_dept, create_by, create_time, remark) values
(1777730000000000011, 'H200 · 16卡算力池', 'NVIDIA H200', 16, '141GB', '128 vCPU', '2TB', '1100GB', '3', 'N', 198000.00, '元/月', '1个月', '0', '智算,大模型训练', '16 卡多卡算力池，面向超大模型训练。', 'Y', 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '规格与价格来自平台上线佐证材料，请核实后调整'),
(1777730000000000012, 'H200 · 8卡单节点', 'NVIDIA H200', 8, '141GB', '64 vCPU', '1TB', '1060GB', '3', 'N', 99000.00, '元/月', '1个月', '0', '智算,训练验证', '8 卡单节点，面向高性能单节点训练与验证。', 'Y', 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '规格与价格来自平台上线佐证材料，请核实后调整');

insert ignore into portal_agent (agent_id, name, category, icon, description, tags, app_url, open_mode, need_login, is_recommend, sort, view_count, status, create_dept, create_by, create_time, remark) values
(1777720000000000011, '会议纪要助手', '3', '🗒️', '粘贴会议记录或转写文本，自动整理会议要点、决议事项与待办清单。', '纪要,办公', '', '1', 'Y', 'Y', 0, 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，在 Dify 发布应用后填写应用地址'),
(1777720000000000012, 'Excel公式助手', '3', '🧮', '描述表格计算需求，自动生成 Excel / WPS 公式并解释用法。', 'Excel,公式', '', '1', 'Y', 'Y', 0, 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，在 Dify 发布应用后填写应用地址'),
(1777720000000000013, '财税预警助手', '5', '💹', '梳理企业财税数据，提示常见税务风险点与合规建议，适合 OPC 创业者自查。', '财税,风险', '', '1', 'Y', 'Y', 0, 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，在 Dify 发布应用后填写应用地址'),
(1777720000000000014, '经济发展报告助手', '6', '📈', '基于公开数据生成区域经济发展分析报告的框架与要点。', '区域经济,报告', '', '1', 'Y', 'Y', 0, 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，在 Dify 发布应用后填写应用地址');

-- 运营总览查询权限（后台首页待办面板）
insert ignore into sys_menu values(1777400000000000190, '运营总览查询', 1777400000000000001, 10, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:stats:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- 门户模块（ruoyi-portal）：表结构、字典、菜单、示例数据
-- 可重复执行：建表用 if not exists，数据用 insert ignore
-- ----------------------------
SET NAMES utf8mb4;

-- ----------------------------
-- 1、门户资讯表
-- ----------------------------
create table if not exists portal_news (
    news_id           bigint(20)      not null                   comment '资讯ID',
    title             varchar(200)    not null                   comment '标题',
    category          char(1)         default '1'                comment '分类（1平台动态 2政策资讯 3行业资讯）',
    cover             varchar(500)    default null               comment '封面图地址',
    summary           varchar(500)    default null               comment '摘要',
    content           longtext                                   comment '正文',
    source            varchar(100)    default null               comment '来源',
    is_top            char(1)         default 'N'                comment '是否置顶（Y是 N否）',
    publish_time      datetime        default null               comment '发布时间',
    view_count        int(11)         default 0                  comment '浏览量',
    status            char(1)         default '0'                comment '状态（0上架 1下架）',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (news_id)
) engine=innodb comment = '门户资讯表';

-- ----------------------------
-- 2、门户模型表
-- ----------------------------
create table if not exists portal_model (
    model_id          bigint(20)      not null                   comment '模型ID',
    model_name        varchar(100)    not null                   comment '模型标识（调用接口时使用）',
    display_name      varchar(100)    default null               comment '展示名称',
    vendor            varchar(50)     default null               comment '厂商',
    model_type        char(1)         default '1'                comment '模型类型（1文本 2多模态 3图像 4视频 5语音 6向量）',
    tags              varchar(255)    default null               comment '标签，逗号分隔',
    context_length    varchar(20)     default null               comment '上下文长度',
    description       varchar(1000)   default null               comment '简介',
    input_price       decimal(12,4)   default null               comment '输入价格',
    output_price      decimal(12,4)   default null               comment '输出价格',
    price_unit        varchar(30)     default null               comment '计价单位',
    price_note        varchar(50)     default null               comment '价格说明',
    icon              varchar(500)    default null               comment '图标地址',
    is_recommend      char(1)         default 'N'                comment '是否推荐（Y是 N否）',
    sort              int(4)          default 0                  comment '排序',
    source            char(1)         default '1'                comment '来源（1手工录入 2new-api同步）',
    status            char(1)         default '0'                comment '状态（0上架 1下架）',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (model_id),
    unique key uk_portal_model_name (model_name)
) engine=innodb comment = '门户模型表';

-- ----------------------------
-- 3、门户智能体表
-- ----------------------------
create table if not exists portal_agent (
    agent_id          bigint(20)      not null                   comment '智能体ID',
    name              varchar(100)    not null                   comment '名称',
    category          char(1)         default '9'                comment '分类（1智能客服 2营销文案 3办公助手 4研发助手 5数据分析 6政务服务 9其他）',
    icon              varchar(500)    default null               comment '图标地址或Emoji',
    description       varchar(1000)   default null               comment '简介',
    tags              varchar(255)    default null               comment '标签，逗号分隔',
    app_url           varchar(500)    default null               comment '应用地址（Dify 应用分享链接）',
    open_mode         char(1)         default '1'                comment '打开方式（1页面内嵌 2新窗口）',
    need_login        char(1)         default 'Y'                comment '是否需要登录（Y是 N否）',
    is_recommend      char(1)         default 'N'                comment '是否推荐（Y是 N否）',
    sort              int(4)          default 0                  comment '排序',
    view_count        int(11)         default 0                  comment '浏览量',
    status            char(1)         default '0'                comment '状态（0上架 1下架）',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (agent_id)
) engine=innodb comment = '门户智能体表';

-- ----------------------------
-- 4、门户算力资源表
-- ----------------------------
create table if not exists portal_compute (
    compute_id        bigint(20)      not null                   comment '算力资源ID',
    name              varchar(100)    not null                   comment '产品名称',
    gpu_model         varchar(50)     default null               comment 'GPU/NPU 型号',
    gpu_count         int(4)          default null               comment '卡数',
    gpu_memory        varchar(30)     default null               comment '单卡显存',
    cpu               varchar(30)     default null               comment 'CPU',
    memory            varchar(30)     default null               comment '内存',
    storage           varchar(30)     default null               comment '存储',
    deploy_type       char(1)         default '1'                comment '部署方式（1裸金属 2虚拟机 3容器）',
    is_domestic       char(1)         default 'N'                comment '是否国产（Y是 N否）',
    price             decimal(12,2)   default null               comment '参考价格，为空时显示咨询报价',
    price_unit        varchar(20)     default '元/月'             comment '计价单位',
    min_term          varchar(20)     default null               comment '最短租期',
    stock_status      char(1)         default '0'                comment '库存状态（0充足 1紧张 2售罄）',
    tags              varchar(255)    default null               comment '标签，逗号分隔',
    description       varchar(1000)   default null               comment '简介',
    is_recommend      char(1)         default 'N'                comment '是否推荐（Y是 N否）',
    sort              int(4)          default 0                  comment '排序',
    status            char(1)         default '0'                comment '状态（0上架 1下架）',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (compute_id)
) engine=innodb comment = '门户算力资源表';

-- ----------------------------
-- 5、算力申请表
-- ----------------------------
create table if not exists portal_compute_apply (
    apply_id          bigint(20)      not null                   comment '申请ID',
    compute_id        bigint(20)      not null                   comment '算力资源ID',
    compute_name      varchar(100)    default null               comment '产品名称（提交时的快照）',
    company_name      varchar(100)    not null                   comment '企业名称',
    contact_name      varchar(50)     not null                   comment '联系人',
    contact_phone     varchar(20)     not null                   comment '联系电话',
    quantity          int(4)          default 1                  comment '数量（台）',
    duration_months   int(4)          default 1                  comment '租用时长（月）',
    purpose           varchar(500)    default null               comment '用途说明',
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
    key idx_portal_apply_create_by (create_by)
) engine=innodb comment = '算力申请表';

-- ----------------------------
-- 字典
-- ----------------------------
insert ignore into sys_dict_type values(1777500000000000001, '门户上架状态', 'portal_publish_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '门户内容上架状态');
insert ignore into sys_dict_type values(1777500000000000002, '资讯分类', 'portal_news_category', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '门户资讯分类');
insert ignore into sys_dict_type values(1777500000000000003, '模型类型', 'portal_model_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '模型广场模型类型');
insert ignore into sys_dict_type values(1777500000000000004, '智能体分类', 'portal_agent_category', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '智能体广场分类');
insert ignore into sys_dict_type values(1777500000000000005, '算力部署方式', 'portal_deploy_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '算力资源部署方式');
insert ignore into sys_dict_type values(1777500000000000006, '算力库存状态', 'portal_stock_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '算力资源库存状态');
insert ignore into sys_dict_type values(1777500000000000007, '算力申请状态', 'portal_apply_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '算力申请审核状态');
insert ignore into sys_dict_type values(1777500000000000008, '智能体打开方式', 'portal_open_mode', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '智能体打开方式');
insert ignore into sys_dict_type values(1777500000000000009, '模型数据来源', 'portal_model_source', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '模型数据来源');

insert ignore into sys_dict_data values(1777600000000000001, 1, '上架', '0', 'portal_publish_status', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000002, 2, '下架', '1', 'portal_publish_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000011, 1, '平台动态', '1', 'portal_news_category', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000012, 2, '政策资讯', '2', 'portal_news_category', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000013, 3, '行业资讯', '3', 'portal_news_category', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000021, 1, '文本', '1', 'portal_model_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000022, 2, '多模态', '2', 'portal_model_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000023, 3, '图像', '3', 'portal_model_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000024, 4, '视频', '4', 'portal_model_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000025, 5, '语音', '5', 'portal_model_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000026, 6, '向量', '6', 'portal_model_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000031, 1, '智能客服', '1', 'portal_agent_category', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000032, 2, '营销文案', '2', 'portal_agent_category', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000033, 3, '办公助手', '3', 'portal_agent_category', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000034, 4, '研发助手', '4', 'portal_agent_category', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000035, 5, '数据分析', '5', 'portal_agent_category', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000036, 6, '政务服务', '6', 'portal_agent_category', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000037, 9, '其他', '9', 'portal_agent_category', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000041, 1, '裸金属', '1', 'portal_deploy_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000042, 2, '虚拟机', '2', 'portal_deploy_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000043, 3, '容器', '3', 'portal_deploy_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000051, 1, '充足', '0', 'portal_stock_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000052, 2, '紧张', '1', 'portal_stock_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000053, 3, '售罄', '2', 'portal_stock_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000061, 1, '待审核', '0', 'portal_apply_status', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000062, 2, '已通过', '1', 'portal_apply_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000063, 3, '已驳回', '2', 'portal_apply_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000064, 4, '已取消', '3', 'portal_apply_status', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000071, 1, '页面内嵌', '1', 'portal_open_mode', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000072, 2, '新窗口打开', '2', 'portal_open_mode', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000081, 1, '手工录入', '1', 'portal_model_source', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000082, 2, 'new-api同步', '2', 'portal_model_source', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- 菜单：门户管理
-- ----------------------------
insert ignore into sys_menu values(1777400000000000001, '门户管理', 0, 0, 'portal', '', '', 'N', 'Y', 'M', '0', '0', '', 'international', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '门户管理目录');
insert ignore into sys_menu values(1777400000000000011, '资讯管理', 1777400000000000001, 1, 'news', 'portal/news/index', '', 'N', 'Y', 'C', '0', '0', 'portal:news:list', 'documentation', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '门户资讯菜单');
insert ignore into sys_menu values(1777400000000000012, '模型广场', 1777400000000000001, 2, 'model', 'portal/model/index', '', 'N', 'Y', 'C', '0', '0', 'portal:model:list', 'component', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '模型广场菜单');
insert ignore into sys_menu values(1777400000000000013, '智能体广场', 1777400000000000001, 3, 'agent', 'portal/agent/index', '', 'N', 'Y', 'C', '0', '0', 'portal:agent:list', 'peoples', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '智能体广场菜单');
insert ignore into sys_menu values(1777400000000000014, '算力资源', 1777400000000000001, 4, 'compute', 'portal/compute/index', '', 'N', 'Y', 'C', '0', '0', 'portal:compute:list', 'server', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '算力资源菜单');
insert ignore into sys_menu values(1777400000000000015, '算力申请', 1777400000000000001, 5, 'computeApply', 'portal/computeApply/index', '', 'N', 'Y', 'C', '0', '0', 'portal:computeApply:list', 'form', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '算力申请审核菜单');

insert ignore into sys_menu values(1777400000000000101, '资讯查询', 1777400000000000011, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:news:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000102, '资讯新增', 1777400000000000011, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:news:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000103, '资讯修改', 1777400000000000011, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:news:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000104, '资讯删除', 1777400000000000011, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:news:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000111, '模型查询', 1777400000000000012, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:model:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000112, '模型新增', 1777400000000000012, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:model:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000113, '模型修改', 1777400000000000012, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:model:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000114, '模型删除', 1777400000000000012, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:model:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000115, '同步new-api', 1777400000000000012, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:model:sync', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000121, '智能体查询', 1777400000000000013, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:agent:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000122, '智能体新增', 1777400000000000013, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:agent:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000123, '智能体修改', 1777400000000000013, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:agent:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000124, '智能体删除', 1777400000000000013, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:agent:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000131, '算力查询', 1777400000000000014, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:compute:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000132, '算力新增', 1777400000000000014, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:compute:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000133, '算力修改', 1777400000000000014, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:compute:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000134, '算力删除', 1777400000000000014, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:compute:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000141, '申请查询', 1777400000000000015, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:computeApply:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000142, '申请审核', 1777400000000000015, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:computeApply:audit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000143, '申请删除', 1777400000000000015, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:computeApply:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- 示例数据（可在管理后台修改或删除）
-- ----------------------------
insert ignore into portal_news (news_id, title, category, summary, content, source, is_top, publish_time, view_count, status, create_dept, create_by, create_time, remark) values
(1777700000000000001, '平台上线：模型、智能体、算力一站式获取', '1', '平台聚合大模型接口、行业智能体与算力资源，企业可以在线选型、体验和申请。', '<p>这是一条示例资讯，可以在管理后台「门户管理 → 资讯管理」中修改或删除。</p><p>平台提供模型广场、智能体广场、算力资源三个频道：模型广场统一接入多家厂商的大模型接口；智能体广场提供开箱即用的行业智能体；算力资源支持在线提交申请，由运营人员审核开通。</p>', '平台运营', 'Y', sysdate(), 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据'),
(1777700000000000002, '算力资源申请流程说明', '1', '选择算力规格、在线填写申请，运营人员审核通过后联系开通。', '<p>这是一条示例资讯。</p><p>申请流程：1. 在「算力资源」页面选择规格；2. 登录后填写企业名称、联系人、数量和租用时长；3. 运营人员在管理后台审核；4. 审核结果可在「个人中心 → 我的申请」查看。</p>', '平台运营', 'N', sysdate(), 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据'),
(1777700000000000003, '企业落地大模型应用的几点建议', '3', '从明确场景、选择模型到搭建智能体，梳理大模型应用落地的常见步骤。', '<p>这是一条示例资讯。</p><p>建议从高频、规则清晰的场景入手，例如客服问答、公文写作、数据分析；先用通用模型快速验证效果，再结合企业知识库搭建智能体，逐步扩大使用范围。</p>', '平台运营', 'N', sysdate(), 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据');

insert ignore into portal_model (model_id, model_name, display_name, vendor, model_type, tags, description, price_note, is_recommend, sort, source, status, create_dept, create_by, create_time, remark) values
(1777710000000000001, 'deepseek-chat', 'DeepSeek 对话模型', 'DeepSeek', '1', '通用对话,代码', '通用对话模型，适合问答、写作、代码生成等场景。', '以控制台实际计费为准', 'Y', 1, '1', '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据'),
(1777710000000000002, 'deepseek-reasoner', 'DeepSeek 推理模型', 'DeepSeek', '1', '深度推理,数学', '具备长链路推理能力，适合复杂分析、数学与逻辑任务。', '以控制台实际计费为准', 'Y', 2, '1', '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据'),
(1777710000000000003, 'qwen-plus', '通义千问 Plus', '阿里云', '1', '通用对话,长文本', '效果、速度和成本均衡的通用模型，适合大多数业务场景。', '以控制台实际计费为准', 'Y', 3, '1', '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据'),
(1777710000000000004, 'glm-4-plus', 'GLM-4-Plus', '智谱', '1', '通用对话,工具调用', '通用对话模型，支持工具调用，适合构建智能体。', '以控制台实际计费为准', 'Y', 4, '1', '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据'),
(1777710000000000005, 'qwen-vl-plus', '通义千问 VL Plus', '阿里云', '2', '图像理解,多模态', '视觉语言模型，可以理解图片内容并进行问答。', '以控制台实际计费为准', 'N', 5, '1', '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据'),
(1777710000000000006, 'text-embedding-v3', '通用文本向量 v3', '阿里云', '6', '向量,知识库', '文本向量模型，适合知识库检索、语义搜索。', '以控制台实际计费为准', 'N', 6, '1', '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据');

insert ignore into portal_agent (agent_id, name, category, icon, description, tags, app_url, open_mode, need_login, is_recommend, sort, view_count, status, create_dept, create_by, create_time, remark) values
(1777720000000000001, '智能客服助手', '1', '💬', '基于企业知识库自动回答客户咨询，支持多轮对话。', '知识库,多轮对话', '', '1', 'Y', 'Y', 1, 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，在 Dify 发布应用后填写应用地址'),
(1777720000000000002, '公文写作助手', '3', '📝', '按公文格式生成通知、请示、报告等材料初稿。', '写作,公文', '', '1', 'Y', 'Y', 2, 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，在 Dify 发布应用后填写应用地址'),
(1777720000000000003, '营销文案生成', '2', '📣', '输入产品卖点，生成适合不同平台的营销文案和标题。', '营销,文案', '', '1', 'Y', 'Y', 3, 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，在 Dify 发布应用后填写应用地址'),
(1777720000000000004, '代码评审助手', '4', '💻', '粘贴代码片段，给出缺陷、风格和性能方面的改进建议。', '研发,代码', '', '1', 'Y', 'Y', 4, 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，在 Dify 发布应用后填写应用地址'),
(1777720000000000005, '数据分析助手', '5', '📊', '描述数据或粘贴表格，自动整理分析结论和图表建议。', '数据,报表', '', '1', 'Y', 'N', 5, 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，在 Dify 发布应用后填写应用地址'),
(1777720000000000006, '政策问答助手', '6', '📜', '解读惠企政策条款，帮助企业快速找到可申报的项目。', '政策,问答', '', '1', 'Y', 'N', 6, 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据，在 Dify 发布应用后填写应用地址');

insert ignore into portal_compute (compute_id, name, gpu_model, gpu_count, gpu_memory, cpu, memory, storage, deploy_type, is_domestic, price_unit, min_term, stock_status, tags, description, is_recommend, sort, status, create_dept, create_by, create_time, remark) values
(1777730000000000001, 'A100 80G · 8卡裸金属', 'NVIDIA A100', 8, '80GB', '128 vCPU', '1024GB', '4TB NVMe', '1', 'N', '元/月', '1个月', '0', '训练,大模型', '适合大模型训练与全参数微调。', 'Y', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据'),
(1777730000000000002, 'H20 96G · 8卡虚拟机', 'NVIDIA H20', 8, '96GB', '96 vCPU', '768GB', '2TB NVMe', '2', 'N', '元/月', '1个月', '1', '推理,微调', '适合大模型推理服务部署与 LoRA 微调。', 'Y', 2, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据'),
(1777730000000000003, 'RTX 4090 24G · 8卡容器', 'NVIDIA RTX 4090', 8, '24GB', '64 vCPU', '512GB', '1TB NVMe', '3', 'N', '元/月', '1个月', '0', '推理,开发测试', '性价比高，适合模型推理、PoC 验证和开发测试。', 'Y', 3, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据'),
(1777730000000000004, '昇腾 910B · 8卡裸金属', '华为昇腾 910B', 8, '64GB', '192 vCPU', '1536GB', '4TB NVMe', '1', 'Y', '元/月', '3个月', '0', '国产化,训练', '国产算力，适合信创场景下的模型训练与推理。', 'Y', 4, '0', 1761000000000000103, 1761100000000000001, sysdate(), '示例数据');

-- ----------------------------
-- 开启门户用户自助注册
-- ----------------------------
update sys_config set config_value = 'true' where config_key = 'sys.account.registerUser';

-- ----------------------------
-- 钱包与券补（路线图第二步 2A，2026-10-26）：一个钱包、一个「我的」、一个申请中心。
-- 券只在公共 AI 平台记账（平台库），园区版、校园版不存券：
--   模型券到账 = 充进该用户的 Token 余额（new-api 只有一份额度），平台按用量「先到期先扣」摊到未到期的券上，到期回收没用完的部分；
--   算力券不进 Token 余额，运营在 ai-ops 审批算力申请时选择用券抵扣。
-- 入驻申请、学生认证由门户推摘要给平台（申请中心统一看，审核通过时按规则自动发券）；AIGC 作品审核通过后同步进门户的作品展厅。
-- 园区版、校园版、公共 AI 平台三个库结构保持一致，三个部署脚本每次部署都执行，可重复执行（建表 if not exists，补字段先查再加）。
-- 菜单与字典只在平台库（platform/ai/platform-wallet.sql）。
-- ----------------------------
SET NAMES utf8mb4;

create table if not exists portal_voucher_rule (
    rule_id         bigint(20)    not null                   comment '规则ID',
    rule_name       varchar(60)   not null                   comment '券名称（用户在钱包里看到的名字）',
    voucher_type    char(1)       not null default '1'       comment '券种（1模型券：充进 Token 余额，先扣券后扣余额 2算力券：审批算力申请时抵扣）',
    amount          decimal(10,2) not null default 0         comment '每张面值（元）',
    valid_days      int(6)        not null default 30        comment '有效期（天，从发放时算）',
    scope_note      varchar(200)  default null               comment '用途说明（用户在钱包里看到）',
    trigger_event   varchar(32)   not null default 'none'    comment '自动发放时机（none 只用于批量发放，park_settle 园区版入驻审核通过，edu_student 校园版学生认证通过，edu_settle 校园版加入申请通过）',
    status          char(1)       not null default '1'       comment '自动发放（0开启 1关闭）；默认关闭',
    enable_time     datetime      default null               comment '最近一次开启自动发放的时间：只给这之后审核通过的发',
    sort            int(4)        default 0                  comment '排序',
    create_dept     bigint(20)    default null               comment '创建部门',
    create_by       bigint(20)    default null               comment '创建者',
    create_time     datetime                                 comment '创建时间',
    update_by       bigint(20)    default null               comment '更新者',
    update_time     datetime                                 comment '更新时间',
    remark          varchar(500)  default null               comment '备注',
    primary key (rule_id)
) engine=innodb comment = '券种与发放规则';

create table if not exists portal_voucher (
    voucher_id      bigint(20)    not null                   comment '券ID',
    user_id         bigint(20)    not null                   comment '持券人（公共 AI 平台用户ID）',
    voucher_type    char(1)       not null                   comment '券种（1模型券 2算力券）',
    voucher_name    varchar(60)   not null                   comment '券名称（发放时的快照）',
    amount          decimal(10,2) not null                   comment '面值（元）',
    quota           bigint(20)    default null               comment '模型券：充进 Token 账号的额度（500000 = 1 美元）',
    remain_quota    bigint(20)    default null               comment '模型券：剩余额度（按用量先到期先扣摊出来）',
    remain_amount   decimal(12,4) not null default 0         comment '剩余金额（元）：算力券直接记账，模型券由剩余额度折算',
    scope_note      varchar(200)  default null               comment '用途说明（发放时的快照）',
    status          char(1)       not null default '0'       comment '状态（0可用 1已用完 2已过期 3已作废）',
    expire_time     datetime      not null                   comment '到期时间',
    source          varchar(16)   not null                   comment '发放方式（auto 审核通过自动发放 batch 批量发放）',
    edition         varchar(16)   not null                   comment '记入版本（park 园区版 / edu 校园版 / ai 公共 AI 平台），券补报表按它统计',
    rule_id         bigint(20)    default null               comment '发放规则',
    batch_no        varchar(32)   default null               comment '批量发放批次号',
    ref_key         varchar(64)   default null               comment '自动发放的来源（如 park:settle:申请ID）：同一条规则对同一来源只发一次',
    void_quota      bigint(20)    default null               comment '模型券作废时实际回收的额度',
    void_amount     decimal(12,4) default null               comment '作废金额（元）：模型券为实际回收的 min(券剩余, 余额)，算力券为剩余金额',
    void_time       datetime      default null               comment '作废时间（到期或手动）',
    create_dept     bigint(20)    default null               comment '创建部门',
    create_by       bigint(20)    default null               comment '发放人（自动发放为空）',
    create_time     datetime                                 comment '发放时间',
    update_by       bigint(20)    default null               comment '更新者',
    update_time     datetime                                 comment '更新时间',
    remark          varchar(500)  default null               comment '备注',
    primary key (voucher_id),
    unique key uk_voucher_ref (rule_id, ref_key),
    unique key uk_voucher_batch (batch_no, user_id),
    key idx_voucher_user (user_id, status, expire_time),
    key idx_voucher_expire (status, expire_time)
) engine=innodb comment = '用户的券（模型券、算力券）';

create table if not exists portal_voucher_batch (
    batch_no        varchar(32)   not null                   comment '批次号',
    rule_id         bigint(20)    not null                   comment '按哪条券种发',
    voucher_type    char(1)       not null                   comment '券种（快照）',
    voucher_name    varchar(60)   not null                   comment '券名称（快照）',
    amount          decimal(10,2) not null                   comment '每张面值（元，快照）',
    valid_days      int(6)        not null                   comment '有效期（天，快照）',
    target_type     varchar(16)   not null                   comment '发放对象（edition 按版本 phones 按手机号名单）',
    target_value    text                                     comment '版本（park / edu / ai，后缀 :verified 表示只发已入驻、已认证的）或手机号名单',
    user_ids        mediumtext                               comment '预览确认的发放对象（平台用户ID，逗号分隔；服务重启后按它续发）',
    edition         varchar(16)   not null                   comment '记入版本（券补报表按它统计）',
    user_count      int(8)        default 0                  comment '预览确认的人数',
    issued_count    int(8)        default 0                  comment '已发出',
    failed_count    int(8)        default 0                  comment '发放失败',
    status          char(1)       default '0'                comment '状态（0发放中 1已完成 2部分失败）',
    fail_note       varchar(2000) default null               comment '失败原因（前几条）',
    create_dept     bigint(20)    default null               comment '创建部门',
    create_by       bigint(20)    default null               comment '操作人',
    create_time     datetime                                 comment '创建时间',
    update_by       bigint(20)    default null               comment '更新者',
    update_time     datetime                                 comment '更新时间',
    remark          varchar(500)  default null               comment '备注（发放说明）',
    primary key (batch_no)
) engine=innodb comment = '批量发券记录';

create table if not exists portal_voucher_log (
    log_id          bigint(20)    not null                   comment '流水ID',
    voucher_id      bigint(20)    not null                   comment '券ID',
    user_id         bigint(20)    not null                   comment '持券人',
    voucher_type    char(1)       not null                   comment '券种（1模型券 2算力券）',
    edition         varchar(16)   not null                   comment '记入版本',
    event_type      varchar(10)   not null                   comment '类型（issue 发放 use 模型券使用 deduct 算力券抵扣 void 作废）',
    quota           bigint(20)    default null               comment '额度（模型券）',
    amount          decimal(12,4) not null                   comment '金额（元）',
    ref             varchar(64)   default null               comment '关联（批次号、算力申请ID等）',
    create_time     datetime      not null                   comment '时间',
    remark          varchar(500)  default null               comment '说明',
    primary key (log_id),
    key idx_voucher_log_time (create_time, edition),
    key idx_voucher_log_voucher (voucher_id)
) engine=innodb comment = '券流水：发放、使用、抵扣、作废，券补报表的底子';

create table if not exists portal_wallet_account (
    user_id         bigint(20)    not null                   comment '公共 AI 平台用户ID',
    newapi_user_id  bigint(20)    not null                   comment 'Token 超市账号ID',
    used_quota_seen bigint(20)    not null default 0         comment '已经摊到券上的累计用量（Token 超市 used_quota 的水位）',
    create_time     datetime      default null               comment '创建时间',
    update_time     datetime      default null               comment '最近一次记账时间',
    primary key (user_id)
) engine=innodb comment = '钱包记账水位（每人一行，记账时行锁）';

create table if not exists portal_apply_summary (
    summary_id        bigint(20)    not null                 comment '摘要ID',
    source            varchar(16)   not null                 comment '来源版本（park 园区版 / edu 校园版）',
    apply_kind        varchar(16)   not null                 comment '申请类型（settle 入驻 / 加入申请，student 学生认证）',
    ext_apply_id      bigint(20)    not null                 comment '门户里的申请ID',
    ext_user_id       bigint(20)    default null             comment '门户里的用户ID',
    platform_user_id  bigint(20)    default null             comment '公共 AI 平台用户ID（统一认证关联了才有）',
    title             varchar(200)  default null             comment '标题（项目名称 / 学校与院系）',
    applicant         varchar(100)  default null             comment '申请人（姓名、单位）',
    contact_phone     varchar(20)   default null             comment '联系电话',
    status            char(1)       not null                 comment '门户里的状态（0待审核 1已通过 2已驳回 3已取消）',
    audit_remark      varchar(500)  default null             comment '审核意见',
    submit_time       datetime      default null             comment '提交时间',
    audit_time        datetime      default null             comment '审核时间',
    voucher_note      varchar(500)  default null             comment '自动发券结果',
    create_time       datetime      default null             comment '首次推送时间',
    update_time       datetime      default null             comment '最近推送时间',
    primary key (summary_id),
    unique key uk_apply_summary (source, apply_kind, ext_apply_id),
    key idx_apply_summary_user (platform_user_id)
) engine=innodb comment = '门户入驻申请与学生认证的摘要（门户推给平台，申请中心统一看）';

create table if not exists portal_user_site (
    user_id           bigint(20)    not null                 comment '公共 AI 平台用户ID',
    site              varchar(16)   not null                 comment '门户版本（park / edu）',
    ext_user_id       bigint(20)    default null             comment '该门户里的本地用户ID',
    first_time        datetime      default null             comment '第一次进入',
    last_time         datetime      default null             comment '最近一次进入',
    primary key (user_id, site),
    key idx_user_site_site (site)
) engine=innodb comment = '平台用户进入过哪些门户（统一登录时记录，按版本批量发券用）';

-- 以下给已有的表补字段，各自先查再加
-- 我的申请：门户转来的咨询、算力申请记下平台用户（统一认证关联了才有），平台自己的用户也写上，方便「我的申请」统一按平台用户查
set @ddl := if((select count(*) from information_schema.columns
                where table_schema = database() and table_name = 'portal_office_lead' and column_name = 'platform_user_id') = 0,
               'alter table portal_office_lead
                  add column platform_user_id bigint(20) default null comment ''公共 AI 平台用户ID（我的申请按它查）'' after ext_user_id,
                  add key idx_office_lead_platform_user (platform_user_id)',
               'select 1');
prepare add_lead_pu from @ddl;
execute add_lead_pu;
deallocate prepare add_lead_pu;

set @ddl := if((select count(*) from information_schema.columns
                where table_schema = database() and table_name = 'portal_compute_apply' and column_name = 'platform_user_id') = 0,
               'alter table portal_compute_apply
                  add column platform_user_id bigint(20) default null comment ''公共 AI 平台用户ID（我的申请、算力券按它查）'' after ext_user_id,
                  add column voucher_amount decimal(12,4) default null comment ''审批时用算力券抵扣的金额（元）'' after audit_time,
                  add key idx_compute_apply_platform_user (platform_user_id)',
               'select 1');
prepare add_apply_pu from @ddl;
execute add_apply_pu;
deallocate prepare add_apply_pu;

-- 入驻申请 / 学生认证：摘要有没有推给平台（0没推成功，部署后启动时和下一次推送时补推）
set @ddl := if((select count(*) from information_schema.columns
                where table_schema = database() and table_name = 'portal_opc_apply' and column_name = 'platform_sync') = 0,
               'alter table portal_opc_apply add column platform_sync char(1) default ''0'' comment ''摘要是否已推给公共 AI 平台（0未推送 1已推送）'' after audit_time',
               'select 1');
prepare add_opc_sync from @ddl;
execute add_opc_sync;
deallocate prepare add_opc_sync;

set @ddl := if((select count(*) from information_schema.tables
                where table_schema = database() and table_name = 'portal_student_auth') = 1
               and (select count(*) from information_schema.columns
                    where table_schema = database() and table_name = 'portal_student_auth' and column_name = 'platform_sync') = 0,
               'alter table portal_student_auth add column platform_sync char(1) default ''0'' comment ''摘要是否已推给公共 AI 平台（0未推送 1已推送）'' after audit_time',
               'select 1');
prepare add_auth_sync from @ddl;
execute add_auth_sync;
deallocate prepare add_auth_sync;

-- 作品展厅：AIGC 创作平台审核通过的作品同步进来（来源 aigc，链接到 AIGC 的作品页）
set @ddl := if((select count(*) from information_schema.columns
                where table_schema = database() and table_name = 'portal_work' and column_name = 'source') = 0,
               'alter table portal_work
                  add column source varchar(16) default null comment ''来源（空为成员自己提交，aigc 为 AIGC 创作平台审核通过后同步）'' after sort,
                  add column source_ref varchar(64) default null comment ''来源里的作品编号（AIGC 作品ID）'' after source,
                  add column cover_url varchar(500) default null comment ''封面图地址（AIGC 作品的视频封面）'' after source_ref,
                  add column media_url varchar(500) default null comment ''视频地址（AIGC 作品，详情页直接播放）'' after cover_url,
                  add unique key uk_portal_work_source (source, source_ref)',
               'select 1');
prepare add_work_source from @ddl;
execute add_work_source;
deallocate prepare add_work_source;

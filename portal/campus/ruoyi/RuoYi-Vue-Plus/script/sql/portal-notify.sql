-- ----------------------------
-- 通知触达（路线图第二步 2B 前半，2026-10-27）：站内消息与通知短信。
-- 消息只在公共 AI 平台记（平台库），收件人是平台用户：AI 平台「我的 → 消息」统一看，园区版、校园版门户的铃铛跳过去。
-- 同一事件只通知一次（user_id + ref_key 唯一）；一条消息最多发一条短信（message_id 唯一），短信模板号没配之前只记「空跑」。
-- 园区版、校园版、公共 AI 平台三个库结构保持一致，三个部署脚本每次部署都执行，可重复执行。
-- 菜单与字典只在平台库（platform/ai/platform-notify.sql）。
-- ----------------------------
SET NAMES utf8mb4;

create table if not exists portal_message (
    message_id      bigint(20)    not null                   comment '消息ID',
    user_id         bigint(20)    not null                   comment '收件人（公共 AI 平台用户ID）',
    category        varchar(16)   not null                   comment '类别（apply 申请进度 wallet 钱包与券）',
    event           varchar(32)   not null                   comment '事件（apply_result 审核结果 apply_progress 跟进进度 voucher_issued 券到账 voucher_expiring 券快到期 voucher_voided 券作废）',
    title           varchar(100)  not null                   comment '标题',
    content         varchar(500)  default null               comment '正文',
    link            varchar(200)  default null               comment '点开去哪（AI 平台的站内地址，如 /user?tab=wallet）',
    ref_key         varchar(120)  not null                   comment '去重键：同一事件只通知一次（如 compute:申请ID:1）',
    read_flag       char(1)       not null default '0'       comment '已读（0未读 1已读）',
    read_time       datetime      default null               comment '读取时间',
    create_time     datetime                                 comment '通知时间',
    primary key (message_id),
    unique key uk_message_ref (user_id, ref_key),
    key idx_message_user (user_id, read_flag, create_time)
) engine=innodb comment = '站内消息';

create table if not exists portal_sms_log (
    log_id          bigint(20)    not null                   comment '记录ID',
    message_id      bigint(20)    default null               comment '对应的站内消息（运营后台发的测试短信为空）',
    user_id         bigint(20)    not null                   comment '收件人（公共 AI 平台用户ID）',
    phone           varchar(20)   default null               comment '手机号（通知时账号绑定的手机号）',
    event           varchar(32)   not null                   comment '事件（同站内消息）',
    template_key    varchar(16)   not null                   comment '模板用途（approved 审核通过 rejected 审核未通过）',
    template_id     varchar(32)   default null               comment '阿里云模板号（空跑时为空）',
    params          varchar(500)  default null               comment '模板变量（JSON）',
    status          char(1)       not null default '0'       comment '状态（0待发送 1已提交 2空跑 3失败 4不发：没有手机号 5不发：测试号码）',
    biz_id          varchar(64)   default null               comment '阿里云回执号（BizId），查送达情况用',
    error_msg       varchar(500)  default null               comment '失败原因',
    try_count       int(4)        not null default 0         comment '已尝试发送次数',
    send_time       datetime      default null               comment '最近一次发送时间',
    create_time     datetime                                 comment '创建时间',
    primary key (log_id),
    unique key uk_sms_message (message_id),
    key idx_sms_status (status, create_time),
    key idx_sms_user (user_id)
) engine=innodb comment = '通知短信发送记录';

-- 统一认证（2026-10-25）：公共 AI 平台（ai.aiupopc.cn）是账号中心，园区版、校园版门户的登录注册都跳到平台，
-- 平台签发一次性票据，门户后端用票据换到平台用户后，在本门户找到或建一个对应的本地账号（挂入驻、认证、作品等业务数据）。
-- 这张表记下本地账号对应哪个平台用户。门户的部署脚本每次部署都会执行（可重复执行）；公共 AI 平台自己不需要。
create table if not exists portal_account_link (
    user_id           bigint(20)   not null                 comment '本门户的用户ID',
    platform_user_id  bigint(20)   not null                 comment '公共 AI 平台的用户ID',
    phone             varchar(20)  default null             comment '关联时平台账号的手机号',
    create_time       datetime     default null             comment '关联时间',
    update_time       datetime     default null             comment '最近一次统一登录时间',
    primary key (user_id),
    unique key uk_account_link_platform (platform_user_id)
) engine=innodb comment = '门户账号与公共 AI 平台账号的关联';

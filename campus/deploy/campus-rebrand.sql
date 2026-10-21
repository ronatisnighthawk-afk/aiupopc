-- 校园版数据库：AIupOPC 品牌（去掉雄安相关的示例内容、框架自带的作者信息）与结构补丁。可重复执行。
SET NAMES utf8mb4;

alter table portal_job modify city varchar(50) default '线上交付' comment '交付方式 / 工作地点';

update portal_job set city = '线上 / 远程' where job_id in (1777740000000000004, 1777740000000000007);
update portal_job set city = '线上 / 驻场可选' where job_id = 1777740000000000008;
update portal_job set title = '城市文旅：短视频脚本与成片',
    description = '<p>围绕一座城市的季节、非遗与在地生活，做 3 条 30 秒短视频，脚本与成片一起交付。</p><p>鼓励用 AI 工具提高效率，但内容要真实、不能编造事实。</p><p class="tip">这是一条示例任务，用于展示任务广场的样子。</p>'
  where job_id = 1777740000000000006;
update portal_job set city = replace(city, '雄安新区', '线上交付') where city like '%雄安%';

update portal_news set title = 'AIupOPC 校园社区上线：给学生一条完整的成长路径' where news_id = 1777700000000000011;
update portal_news
   set title = replace(title, '雄安OPC校园社区', 'AIupOPC 校园社区'),
       summary = replace(summary, '雄安OPC校园社区', 'AIupOPC 校园社区'),
       content = replace(content, '雄安OPC校园社区', 'AIupOPC 校园社区')
 where title like '%雄安%' or summary like '%雄安%' or content like '%雄安%';

update sys_user set nick_name = '平台管理员', email = '', phone_number = '' where user_name = 'admin';
update sys_dept set dept_name = 'AIupOPC 校园社区', leader = null, phone = null, email = null where dept_id = 1761000000000000100;
update sys_dept set dept_name = '运营中心', phone = null, email = null where dept_id = 1761000000000000101;
update sys_dept set dept_name = '服务中心', phone = null, email = null where dept_id = 1761000000000000102;
update sys_dept set dept_name = '社区运营部', phone = null, email = null where dept_id = 1761000000000000103;

select 'remaining xiongan rows' as k,
       (select count(*) from portal_job where concat_ws(' ', title, city, description) like '%雄安%')
     + (select count(*) from portal_news where concat_ws(' ', title, summary, content) like '%雄安%') as n;

-- 结构补丁：校园社区账号与 Token 平台（两个版本共用的 new-api）账号打通，第一次用到 AI 能力时自动开通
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

-- 门户（pc 客户端）开放短信验证码登录，2026-10-21
update sys_client set grant_type = 'password,sms,social' where client_id = 'e5cd7e4891bf95d1d19206ce24a7b32e';

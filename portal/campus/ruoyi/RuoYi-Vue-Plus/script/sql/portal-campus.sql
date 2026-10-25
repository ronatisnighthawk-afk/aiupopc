-- ----------------------------
-- 雄安OPC校园社区：学生认证，以及后台里"基地/入驻"旧叫法的更新
-- 在 portal-xiongan.sql 之后执行；可重复执行：建表用 if not exists，数据用 insert ignore / update
-- ----------------------------
SET NAMES utf8mb4;

-- ----------------------------
-- 1、学生认证表
-- ----------------------------
create table if not exists portal_student_auth (
    auth_id           bigint(20)      not null                   comment '认证ID',
    real_name         varchar(50)     not null                   comment '真实姓名',
    school            varchar(100)    not null                   comment '学校名称',
    college           varchar(100)    default null               comment '院系/专业',
    degree            char(1)         default '2'                comment '学历层次（1专科 2本科 3硕士 4博士）',
    entry_year        int(4)          not null                   comment '入学年份',
    chsi_code         varchar(40)     not null                   comment '学信网在线验证码（已去空格、转大写）',
    contact_phone     varchar(20)     default null               comment '联系电话',
    track             char(1)         default null               comment '感兴趣的赛道（1校园生活 2数字城市 3文旅非遗 4商业变现）',
    status            char(1)         default '0'                comment '状态（0待审核 1已通过 2已驳回 3已撤回）',
    audit_remark      varchar(500)    default null               comment '审核意见',
    audit_by          bigint(20)      default null               comment '审核人',
    audit_time        datetime        default null               comment '审核时间',
    quota_status      char(1)         default '0'                comment '额度发放状态（0未发放 1已发放 2发放失败）',
    quota_remark      varchar(255)    default null               comment '额度发放说明',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者（申请人）',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (auth_id),
    key idx_portal_student_auth_create_by (create_by),
    key idx_portal_student_auth_code (chsi_code)
) engine=innodb comment = '学生认证表';

-- ----------------------------
-- 2、字典：学历层次、社区赛道（认证状态沿用 portal_apply_status）
-- ----------------------------
insert ignore into sys_dict_type values(1777500000000000018, '学历层次', 'portal_student_degree', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '学生认证学历层次');
insert ignore into sys_dict_type values(1777500000000000019, '社区赛道', 'portal_student_track', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '校园社区的四条赛道');

insert ignore into sys_dict_data values(1777600000000000165, 1, '专科', '1', 'portal_student_degree', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000166, 2, '本科', '2', 'portal_student_degree', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000167, 3, '硕士', '3', 'portal_student_degree', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000168, 4, '博士', '4', 'portal_student_degree', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert ignore into sys_dict_data values(1777600000000000169, 1, 'AI+校园生活', '1', 'portal_student_track', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000170, 2, 'AI+数字城市', '2', 'portal_student_track', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000171, 3, 'AI+文旅非遗', '3', 'portal_student_track', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000172, 4, 'AI+商业变现', '4', 'portal_student_track', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- 3、后台菜单：平台运营 → 学生认证（排在最前面）
-- ----------------------------
insert ignore into sys_menu values(1777400000000000020, '学生认证', 1777400000000000001, 0, 'studentAuth', 'portal/studentAuth/index', '', 'N', 'Y', 'C', '0', '0', 'portal:studentAuth:list', 'education', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '学生认证审核菜单');
insert ignore into sys_menu values(1777400000000000201, '学生认证查询', 1777400000000000020, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:studentAuth:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000202, '学生认证审核', 1777400000000000020, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:studentAuth:audit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000203, '学生认证删除', 1777400000000000020, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:studentAuth:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- 4、旧叫法更新：和门户上的说法保持一致
-- ----------------------------
update sys_menu set menu_name = '加入申请', remark = '加入社区申请审核菜单' where menu_id = 1777400000000000016;
update sys_menu set menu_name = '任务管理', remark = '任务广场：任务与岗位管理' where menu_id = 1777400000000000017;
update sys_menu set menu_name = '任务报名', remark = '任务广场：报名与投递处理' where menu_id = 1777400000000000018;

update sys_dict_type set dict_name = '加入方式', remark = '加入社区的参与方式' where dict_type = 'portal_opc_settle_type';
update sys_dict_data set dict_label = '个人成员（在校学生）' where dict_code = 1777600000000000111;
update sys_dict_data set dict_label = '已注册一人公司' where dict_code = 1777600000000000112;
update sys_dict_data set dict_label = '智能体/应用上架' where dict_code = 1777600000000000143;
update sys_dict_data set dict_label = '社区动态' where dict_code = 1777600000000000011;
update sys_dict_data set dict_label = '政策解读' where dict_code = 1777600000000000012;
update sys_dict_data set dict_label = '行业观察' where dict_code = 1777600000000000013;

-- ----------------------------
-- 5、任务广场：赛道、截止日期，以及门户用户发布任务的审核
-- MySQL 8.4 没有 add column if not exists，先查 information_schema 再决定加不加，脚本可重复执行
-- ----------------------------
set @ddl = (select if(count(*) = 0, 'alter table portal_job add column track char(1) default null comment ''赛道（1校园生活 2数字城市 3文旅非遗 4商业变现）'' after category', 'do 0') from information_schema.columns where table_schema = database() and table_name = 'portal_job' and column_name = 'track');
prepare stmt from @ddl; execute stmt; deallocate prepare stmt;
set @ddl = (select if(count(*) = 0, 'alter table portal_job add column deadline date default null comment ''报名截止日期'' after track', 'do 0') from information_schema.columns where table_schema = database() and table_name = 'portal_job' and column_name = 'deadline');
prepare stmt from @ddl; execute stmt; deallocate prepare stmt;
set @ddl = (select if(count(*) = 0, 'alter table portal_job add column publisher_id bigint(20) default null comment ''门户发布人（为空表示后台录入）'' after status', 'do 0') from information_schema.columns where table_schema = database() and table_name = 'portal_job' and column_name = 'publisher_id');
prepare stmt from @ddl; execute stmt; deallocate prepare stmt;
set @ddl = (select if(count(*) = 0, 'alter table portal_job add column contact_info varchar(100) default null comment ''发布方联系方式（只在后台展示）'' after publisher_id', 'do 0') from information_schema.columns where table_schema = database() and table_name = 'portal_job' and column_name = 'contact_info');
prepare stmt from @ddl; execute stmt; deallocate prepare stmt;
set @ddl = (select if(count(*) = 0, 'alter table portal_job add column audit_status char(1) not null default ''1'' comment ''审核状态（0待审核 1已通过 2已驳回 3已撤回）'' after contact_info', 'do 0') from information_schema.columns where table_schema = database() and table_name = 'portal_job' and column_name = 'audit_status');
prepare stmt from @ddl; execute stmt; deallocate prepare stmt;
set @ddl = (select if(count(*) = 0, 'alter table portal_job add column audit_remark varchar(500) default null comment ''审核意见'' after audit_status', 'do 0') from information_schema.columns where table_schema = database() and table_name = 'portal_job' and column_name = 'audit_remark');
prepare stmt from @ddl; execute stmt; deallocate prepare stmt;
set @ddl = (select if(count(*) = 0, 'create index idx_portal_job_publisher on portal_job (publisher_id)', 'do 0') from information_schema.statistics where table_schema = database() and table_name = 'portal_job' and index_name = 'idx_portal_job_publisher');
prepare stmt from @ddl; execute stmt; deallocate prepare stmt;

insert ignore into sys_menu values(1777400000000000165, '任务审核', 1777400000000000017, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:job:audit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- 6、示例数据：换成校园社区口径（都标了「示例」，正式运营前在后台替换）
-- ----------------------------
-- ============ 任务广场（portal_job）============
UPDATE portal_job SET
  title = '短视频剪辑与 AIGC 成片：校园宣传片',
  company = '示例任务 · 待企业认领',
  city = '线上交付',
  job_type = '3', category = '4', salary = '按项目结算',
  education = '不限', experience = '有作品优先', headcount = 2,
  tags = 'AIGC,剪辑,短视频',
  description = '<p>用社区提供的视频生成工具，完成一条 60 秒左右的校园宣传片，包含脚本、分镜、成片与一次修改。</p><p>适合想把 AIGC 工具练熟、同时攒作品的同学。交付后作品可放进你的作品集。</p><p class="tip">这是一条示例任务，用于展示任务广场的样子。</p>'
WHERE job_id = 1777740000000000001;

UPDATE portal_job SET
  title = '小程序开发：社团活动报名工具',
  company = '示例任务 · 待企业认领',
  city = '线上交付',
  job_type = '3', category = '1', salary = '按项目结算',
  education = '不限', experience = '会一种前端框架即可', headcount = 1,
  tags = '微信小程序,前端,低代码',
  description = '<p>做一个轻量的活动报名小程序：发布活动、报名、签到、导出名单。允许用低代码或 AI 辅助开发。</p><p>验收标准是能真实跑起来，有一次线上活动的使用记录。</p><p class="tip">这是一条示例任务，用于展示任务广场的样子。</p>'
WHERE job_id = 1777740000000000002;

UPDATE portal_job SET
  title = '公众号配图与排版（长期合作）',
  company = '示例任务 · 待企业认领',
  city = '线上交付',
  job_type = '3', category = '3', salary = '按篇结算',
  education = '不限', experience = '经验不限', headcount = 3,
  tags = 'AI作图,排版,设计',
  description = '<p>每周 2—3 篇公众号推文的配图与排版，图可以用 AI 生成，但要统一风格、可商用。</p><p>长期合作，做得好可以转成固定供稿。</p><p class="tip">这是一条示例任务，用于展示任务广场的样子。</p>'
WHERE job_id = 1777740000000000003;

UPDATE portal_job SET
  title = 'AI 训练师实习：数据标注与模型评测',
  company = '示例岗位 · 待企业认领',
  city = '线上 / 雄安新区',
  job_type = '2', category = '2', salary = '实习补贴面议',
  education = '在校生', experience = '在校生', headcount = 5,
  tags = '数据标注,模型评测,提示词',
  description = '<p>参与训练数据的标注与清洗，按评测标准给模型输出打分，整理常见问题。</p><p>不需要写代码，细心、有耐心即可，是接触大模型工作流最快的入口。</p><p class="tip">这是一条示例岗位，用于展示任务广场的样子。</p>'
WHERE job_id = 1777740000000000004;

UPDATE portal_job SET
  title = '智能体搭建：课程答疑助手',
  company = '示例任务 · 待老师认领',
  city = '线上交付',
  job_type = '3', category = '2', salary = '按项目结算',
  education = '不限', experience = '用过智能体平台优先', headcount = 1,
  tags = '智能体,知识库,RAG',
  description = '<p>把一门课的讲义、作业和常见问题整理成知识库，搭一个能回答课程问题的智能体。</p><p>要求答得准、答不出来时能老实说不知道，并给出参考资料出处。</p><p class="tip">这是一条示例任务，用于展示任务广场的样子。</p>'
WHERE job_id = 1777740000000000005;

UPDATE portal_job SET
  title = '白洋淀文旅：短视频脚本与成片',
  company = '示例任务 · 待企业认领',
  city = '线上交付',
  job_type = '3', category = '4', salary = '按项目结算',
  education = '不限', experience = '经验不限', headcount = 2,
  tags = '文旅,脚本,AIGC',
  description = '<p>围绕白洋淀的季节、非遗与在地生活，做 3 条 30 秒短视频，脚本与成片一起交付。</p><p>鼓励用 AI 工具提高效率，但内容要真实、不能编造事实。</p><p class="tip">这是一条示例任务，用于展示任务广场的样子。</p>'
WHERE job_id = 1777740000000000006;

UPDATE portal_job SET
  title = '新媒体运营实习（可远程）',
  company = '示例岗位 · 待企业认领',
  city = '线上 / 雄安新区',
  job_type = '2', category = '4', salary = '实习补贴面议',
  education = '在校生', experience = '在校生', headcount = 2,
  tags = '内容运营,选题,数据复盘',
  description = '<p>负责一个账号的选题、成稿与数据复盘，AI 工具随便用，产出以真实数据说话。</p><p class="tip">这是一条示例岗位，用于展示任务广场的样子。</p>'
WHERE job_id = 1777740000000000007;

UPDATE portal_job SET
  title = 'AI 应用开发工程师（面向应届毕业生）',
  company = '示例岗位 · 待企业认领',
  city = '雄安新区',
  job_type = '1', category = '2', salary = '面议',
  education = '本科', experience = '应届/1年以内', headcount = 2,
  tags = '大模型,应用开发,Python',
  description = '<p>参与大模型应用与智能体开发，从需求到上线全流程参与。</p><p>有完整作品集或真实交付经历的同学优先。</p><p class="tip">这是一条示例岗位，用于展示任务广场的样子。</p>'
WHERE job_id = 1777740000000000008;

-- ============ 政策风向标（portal_news）============
UPDATE portal_news SET
  title = '雄安OPC校园社区上线：给学生一条完整的成长路径',
  category = '1', source = '社区运营', summary = '学、练、赛、接、创五步走，社区把工具、任务和比赛放在一起，帮在校学生一步步成为能独立接活的超级个体。',
  content = '<p>雄安OPC校园社区正式上线。我们想解决的问题很具体：AI 工具已经很好用了，但学生普遍缺三样东西——没人带、没地方练、没有真实的活可接。</p><h3>社区提供什么</h3><ul><li><strong>学习地图：</strong>从认知到变现分三个阶段，每个阶段都有明确要做的事。</li><li><strong>AI 工具箱：</strong>模型超市、视频创作、智能体，完成学生认证后可领额度。</li><li><strong>任务广场：</strong>企业和老师发布的真实任务，接单既攒作品也有收入。</li><li><strong>挑战赛：</strong>命题创作，作品直接进入你的作品集。</li></ul><h3>怎么参与</h3><p>注册账号后完成学生认证，即可领取 AI 额度。学生认证功能正在开放中，可以先注册占位。</p>'
WHERE news_id = 1777700000000000011;

UPDATE portal_news SET
  title = '想注册一人公司？先弄清楚这几件事',
  category = '2', source = '社区整理', summary = '主体类型、注册流程、税务申报，以及大学生创业常见的扶持方向。各地口径不同，以当地市场监管和税务部门的说明为准。',
  content = '<p>很多同学问：做 OPC 是不是一定要先注册公司？答案是不一定。先以个人身份接活、把作品和客户攒起来，等收入稳定了再登记注册，通常更稳妥。</p><h3>真要注册，常见有两种主体</h3><ul><li><strong>个体工商户：</strong>手续简单、成本低，适合小额、零散的业务。</li><li><strong>一人有限责任公司：</strong>更正式，方便签合同、开发票，责任和个人财产相对隔离。</li></ul><h3>注册之后别忘了</h3><p>拿到营业执照只是开始，还要按期做税务申报，即使没有收入也要零申报。业务量不大时可以找代账服务。</p><h3>关于扶持政策</h3><p>多地对大学生创业有登记费用减免、创业担保贷款、场地或社保补贴等支持，具体条件和额度各地差别很大。<strong>请以当地市场监管部门、人社部门的官方口径为准</strong>，社区会持续把相关政策整理到这个栏目。</p>'
WHERE news_id = 1777700000000000012;

UPDATE portal_news SET
  title = '首期 AI 创作挑战赛筹备中，面向高校学生征集赛题',
  category = '4', source = '社区运营', summary = '命题创作，用社区的模型和视频工具完成作品。企业和老师可以来出题，把真实需求变成赛题。',
  content = '<p>社区正在筹备首期 AI 创作挑战赛，形式是命题创作：给定赛题，用社区提供的模型、视频生成和智能体工具完成一件完整作品。</p><h3>为什么要办比赛</h3><p>对刚起步的同学来说，比赛是最容易出作品的方式——有截止时间、有明确要求、做完就有东西可以拿出去。优秀作品会展示在社区首页，也会留在参赛者自己的作品集里。</p><h3>企业和老师可以出题</h3><p>如果你手上有真实需求，可以把它变成赛题：既能收到一批解法，也能直接找到合适的承接者。出题意向可以通过「企业合作」提交。</p><p>赛程、奖励和评审方式确定后会在这里公布。</p>'
WHERE news_id = 1777700000000000013;

UPDATE portal_news SET
  title = '什么是 OPC？读懂 AI 时代的「一人公司」',
  category = '3', source = '社区整理', summary = 'OPC 是 One Person Company 的缩写。AI 把很多原本需要团队的活变成一个人能干的活，一个人也能完成从接单到交付的全过程。',
  content = '<p>OPC 是 One Person Company 的缩写，直译是一人公司。它描述的是这样一种工作方式：一个人完成策划、生产、交付和对账的全过程，把重复性的劳动交给 AI。</p><h3>三个特征</h3><ul><li><strong>一个人就是全公司：</strong>没有分工，也就没有沟通损耗，决策快。</li><li><strong>启动成本很低：</strong>一台电脑加几个 AI 工具就能开工，不用囤货、不用租办公室。</li><li><strong>靠作品接活：</strong>客户看的是你交付过什么，而不是你的年龄和头衔。</li></ul><h3>学生的优势在哪</h3><p>在校期间试错成本最低。做砸了只是少睡几晚，而工作以后很难再有这样整块的时间。AI 又抹平了很多工具上的差距，起步不再被经验卡死。</p><h3>从哪开始</h3><p>建议按社区的学习地图走：先搞清楚方向，再把工具练熟，然后用比赛逼自己出作品，最后在任务广场接第一个真实任务。</p>'
WHERE news_id = 1777700000000000014;

update portal_job set track = '1' where job_id in (1777740000000000001, 1777740000000000002, 1777740000000000005) and track is null;
update portal_job set track = '2' where job_id in (1777740000000000004, 1777740000000000008) and track is null;
update portal_job set track = '3' where job_id = 1777740000000000006 and track is null;
update portal_job set track = '4' where job_id in (1777740000000000003, 1777740000000000007) and track is null;

-- ----------------------------
-- 7、作品集：成员主页、作品（先审后发）
-- ----------------------------
create table if not exists portal_member (
    user_id           bigint(20)      not null                   comment '用户ID',
    display_name      varchar(30)     not null                   comment '展示昵称',
    bio               varchar(120)    default null               comment '一句话介绍',
    skills            varchar(120)    default null               comment '技能标签，逗号分隔',
    track             char(1)         default null               comment '主攻赛道（1校园生活 2数字城市 3文旅非遗 4商业变现）',
    homepage_url      varchar(255)    default null               comment '个人链接',
    show_school       char(1)         default 'N'                comment '是否公开学校名称（Y是 N否），只对已认证成员生效',
    status            char(1)         default '0'                comment '状态（0正常 1已隐藏）',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (user_id)
) engine=innodb comment = '成员主页表';

create table if not exists portal_work (
    work_id           bigint(20)      not null                   comment '作品ID',
    title             varchar(60)     not null                   comment '作品名称',
    work_type         char(1)         not null                   comment '作品类型（1短视频 2设计作品 3小程序/应用 4智能体 5文章/报告 9其他）',
    track             char(1)         default null               comment '赛道（1校园生活 2数字城市 3文旅非遗 4商业变现）',
    link_url          varchar(500)    not null                   comment '作品链接（http/https）',
    description       varchar(2000)   default null               comment '作品说明（纯文本）',
    tags              varchar(120)    default null               comment '标签，逗号分隔',
    audit_status      char(1)         default '0'                comment '审核状态（0待审核 1已通过 2已驳回 3已下架）',
    audit_remark      varchar(500)    default null               comment '审核意见',
    audit_by          bigint(20)      default null               comment '审核人',
    audit_time        datetime        default null               comment '审核时间',
    view_count        int(11)         default 0                  comment '浏览量',
    sort              int(4)          default 99                 comment '排序，越小越靠前',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (work_id),
    key idx_portal_work_author (create_by),
    key idx_portal_work_status (audit_status)
) engine=innodb comment = '成员作品表';

insert ignore into sys_dict_type values(1777500000000000020, '作品类型', 'portal_work_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '作品集的作品类型');
insert ignore into sys_dict_type values(1777500000000000021, '作品状态', 'portal_work_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '作品审核状态');

insert ignore into sys_dict_data values(1777600000000000173, 1, '短视频', '1', 'portal_work_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000174, 2, '设计作品', '2', 'portal_work_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000175, 3, '小程序/应用', '3', 'portal_work_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000176, 4, '智能体', '4', 'portal_work_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000177, 5, '文章/报告', '5', 'portal_work_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000178, 9, '其他', '9', 'portal_work_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert ignore into sys_dict_data values(1777600000000000179, 0, '待审核', '0', 'portal_work_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000180, 1, '已通过', '1', 'portal_work_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000181, 2, '已驳回', '2', 'portal_work_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_dict_data values(1777600000000000182, 3, '已下架', '3', 'portal_work_status', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert ignore into sys_menu values(1777400000000000021, '作品审核', 1777400000000000001, 1, 'work', 'portal/work/index', '', 'N', 'Y', 'C', '0', '0', 'portal:work:list', 'star', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '作品集审核菜单');
insert ignore into sys_menu values(1777400000000000211, '作品查询', 1777400000000000021, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:work:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000212, '作品审核', 1777400000000000021, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:work:audit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert ignore into sys_menu values(1777400000000000213, '作品删除', 1777400000000000021, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'portal:work:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- 8、后台清理：隐藏 RuoYi 自带的演示菜单（改回 visible = '0' 即可恢复）
-- ----------------------------
update sys_menu set visible = '1' where parent_id = 0 and menu_name in ('测试菜单', 'PLUS官网');

-- AIupOPC AI 平台数据库的初始化收尾：去掉园区社区的示例内容，换平台的组织名、菜单与字典叫法。
-- 只在平台库首次初始化时执行（compose 挂到 docker-entrypoint-initdb.d，排在表结构和产品目录之后）；园区版、校园版不要执行。
-- 之后在运营后台改的菜单、字典不会被部署覆盖。
SET NAMES utf8mb4;

-- 建表脚本里带的社区示例内容（资讯、需求、智能体、算力、示例模型）：平台的模型由 Token 超市自动同步
delete from portal_news;
delete from portal_job;
delete from portal_agent;
delete from portal_compute;
delete from portal_model;

-- 组织
update sys_dept set dept_name = 'AIupOPC AI 平台' where dept_id = 1761000000000000100;
update sys_dept set dept_name = '平台运营部' where dept_id = 1761000000000000103;

-- 菜单：平台只做 AI 办公、模型 API 和企业采购，园区社区的菜单隐藏（表和权限都保留，需要时在菜单管理里打开）
update sys_menu set visible = '1' where menu_id in (
  1777900000000000005, -- 运营监测
  1777900000000000001, -- 入驻管理
  1777900000000000002, -- 供需对接
  1777400000000000001, -- 内容运营
  1761400000000000008, -- AI会话
  1777400000000000013, -- 智能体广场
  1777400000000000014, -- 算力超市
  1777400000000000015  -- 算力申请
);
update sys_menu set order_num = 0 where menu_id = 1778000000000000001;                                  -- AI 办公与充值
update sys_menu set menu_name = '模型 API', order_num = 1 where menu_id = 1777900000000000004;         -- 原 AI 能力中心
update sys_menu set menu_name = '模型管理' where menu_id = 1777400000000000012;                         -- 原 模型广场
update sys_menu set menu_name = '企业采购与合作', order_num = 2 where menu_id = 1777900000000000003;   -- 原 服务大厅
update sys_menu set menu_name = '采购与合作申请' where menu_id = 1777400000000000019;                   -- 原 服务与合作申请

-- 合作申请类型：平台前台「企业采购与合作」只用这四个编码（见 portal-web/src/platform/constants.ts），换成平台的叫法
update sys_dict_data set dict_label = 'Token 采购 / 充值' where dict_type = 'portal_coop_type' and dict_value = '17';
update sys_dict_data set dict_label = 'AI 办公批量开通 / 培训' where dict_type = 'portal_coop_type' and dict_value = '8';
update sys_dict_data set dict_label = '渠道与推广合作' where dict_type = 'portal_coop_type' and dict_value = '2';
update sys_dict_data set dict_label = '其他问题' where dict_type = 'portal_coop_type' and dict_value = '7';

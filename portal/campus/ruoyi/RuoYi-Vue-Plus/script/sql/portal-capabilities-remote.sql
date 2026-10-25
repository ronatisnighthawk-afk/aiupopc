-- 园区版、校园版专用：模型目录、智能体广场、算力超市和算力申请统一由公共 AI 平台（ai-ops.aiupopc.cn）管理，
-- 本版本运营后台的这几项菜单隐藏（表和权限保留，本地旧数据不再被门户读取）。门户上的页面照常可用，数据走平台。
-- 两版的部署脚本在 portal-capabilities.sql 之后执行，可重复执行；公共 AI 平台自己不要执行。
SET NAMES utf8mb4;
update sys_menu set visible = '1', remark = '模型、智能体、算力目录与算力申请已统一到公共 AI 平台（ai-ops.aiupopc.cn）管理'
 where menu_id in (
  1777400000000000012, -- 模型广场 / 模型超市
  1777400000000000013, -- 智能体广场
  1777400000000000014, -- 算力超市
  1777400000000000015  -- 算力申请
);
-- 园区版后台「AI 能力中心」目录下只有上面三项，一起隐藏（校园版没有这个目录，不受影响）
update sys_menu set visible = '1' where menu_id = 1777900000000000004 and menu_type = 'M';

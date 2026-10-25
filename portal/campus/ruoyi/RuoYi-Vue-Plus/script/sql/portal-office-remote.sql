-- 园区版、校园版专用：AI 办公的产品目录、咨询线索、推广渠道和兑换码统一由公共 AI 平台（ai-ops.aiupopc.cn）管理，
-- 本版本运营后台的「AI 办公与充值」菜单隐藏（表和权限保留）。门户上的 AI 办公页面和兑换入口照常可用，数据走平台。
-- 两版的部署脚本在 portal-office.sql 之后执行，可重复执行；公共 AI 平台自己不要执行。
update sys_menu set visible = '1', remark = 'AI 办公与兑换码已统一到公共 AI 平台（ai-ops.aiupopc.cn）管理'
 where menu_id = 1778000000000000001;

-- 公共 AI 平台运营后台：模型、智能体、算力目录与算力申请统一在这里管理（2026-10-25 起，园区版、校园版只读平台）。
-- platform-init.sql 当初隐藏了智能体广场、算力超市、算力申请；平台库已初始化过，所以由 deploy-platform.sh 每次部署执行本补丁，可重复执行。
SET NAMES utf8mb4;
update sys_menu set visible = '0', remark = '三站共用的目录，园区版、校园版只读平台'
 where menu_id in (
  1777400000000000013, -- 智能体广场
  1777400000000000014, -- 算力超市
  1777400000000000015  -- 算力申请（在「企业采购与合作」下）
);
update sys_menu set menu_name = '能力目录', remark = '模型管理、智能体广场、算力超市（三站共用）'
 where menu_id = 1777900000000000004 and menu_name = '模型 API';

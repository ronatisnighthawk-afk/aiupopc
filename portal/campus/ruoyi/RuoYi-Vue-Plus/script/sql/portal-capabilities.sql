-- 算力超市、智能体广场、模型目录统一到公共 AI 平台（2026-10-25）：表结构补丁。
-- 园区版、校园版、公共 AI 平台三个库结构保持一致，三个部署脚本每次部署都执行，可重复执行。
-- 两版门户用户的算力申请由门户后端转到平台（/portal/internal/compute/apply），平台库记下来自哪个站点、哪个版本的哪个用户。
SET NAMES utf8mb4;

set @ddl := if((select count(*) from information_schema.columns
                where table_schema = database() and table_name = 'portal_compute_apply' and column_name = 'ext_source') = 0,
               'alter table portal_compute_apply
                  add column source_host varchar(100) default null comment ''来源站点（提交时访问的域名，如 ai.aiupopc.cn、park.aiupopc.cn）'' after purpose,
                  add column ext_source varchar(16) default null comment ''来源版本（park 园区版 / edu 校园版，空为平台自己的用户）'' after source_host,
                  add column ext_user_id bigint(20) default null comment ''来源版本里的用户ID'' after ext_source,
                  add key idx_compute_apply_ext (ext_source, ext_user_id)',
               'select 1');
prepare add_apply_ext from @ddl;
execute add_apply_ext;
deallocate prepare add_apply_ext;

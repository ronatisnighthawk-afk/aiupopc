# D 侧直连 new-api Postgres 的表白名单

库：容器 `newapi-postgres-1`（compose 服务 `postgres`），库名 `new-api`，用户 `newapi`。  
范围：角色 D（模型聚合 / Token 超市）的脚本**用 SQL 直接读写**的表。走管理 HTTP API 的（自动定价 PATCH 价格、PUT 渠道）不算直连，列在表后说明。

没有在仓库 SQL 里出现的表，不要假定可以写。上线前在库里执行 `\dt`，把 public 下多出来的表和这张单对一下。列结构以当时的 `\d 表名` 为准；下面列名只写脚本里已经出现的。

## 白名单

| 表 | 谁写（仓库证据） | 用途 | 禁止 |
|---|---|---|---|
| `options` | **写**：`platform/token/newapi-brand.sql`，由 `deploy-token.sh brand` 执行（`insert ... on conflict (key) do update`）。`server/edge/switch-domains.sh` 也会把同一份 SQL 灌进去。**读**：`upgrade-rehearsal.sh` 读键 `LegacyAccessTokenRetireAt`；`switch-domains.sh` 对全部键做 md5，防止切域名时配置被改掉 | 站名、Logo、`ServerAddress`、空的首页、文档链接、`TopUpLink`、`UserUsableGroups`（只留 default）、页脚、关于页。键名以 SQL 文件为准 | 不要 `delete from options`。不要用这份 SQL 写 OIDC 密钥（密钥是 `deploy-platform.sh` 调 `PUT /api/option/` 写的，值会落在这张表里，但不是 D 的 psql）。不要 `select value` 把整表打到日志里 |
| `users` | **写**：`upgrade-prod.sh` 只删除升级检查留下的用户：`delete from users where id = <TEST_USER_ID> and username like 'aiprh%'`，且 ID 必须大于 1。**读**：演练统计 `count(*)`；演练检查 `oidc_id` 列是否还在 | 清掉 `upgrade-check.py` 的临时账号 | 不要删其它用户，不要在 D 的脚本里改 `quota`、`password`、`oidc_id`。绑定 OIDC 是平台 `NewApiDbClient`（`update users set oidc_id`，只填空值），见升级检查单，不属于定价脚本 |
| `channels` | **仓库里没有 INSERT/UPDATE/DELETE**。演练只 `select count(*) from channels` | 确认备份还原出了渠道 | 不要用 SQL 改渠道、模型列表或密钥。改模型列表是自动定价的 `PUT /api/channel/`（`--dry-run` 不会调用；视频/语音/Seedance 在 `media.list_channels` 为 false 时也不会调用） |
| `models` | **D 的 `platform/token/` 不写这张表**。写入在 `platform/ai/sync-model-meta.py`（`deploy-platform.sh` 末尾调用）：没有元数据则 `insert`，简介为空才 `update` 简介。列：`model_name`、`description`、`tags`、`vendor_id`、`status`、`sync_official`、`name_rule`、`created_time`、`updated_time`，并判断 `deleted_at is null` | 把平台目录里的简介补到模型广场。已有简介不覆盖 | 不要为了改价去改 `models`。价格在 `options` 的定价配置里，由管理 API 写。不要把 `sync_official` 改回 1，否则官方同步会盖掉简介 |
| `user_access_tokens` | **写**：`deploy-token.sh` 在指纹不存在时 `insert`（用户 1，名字「AIupOPC 平台服务」，`token_hash`、`token_hint` 后四位、`scopes`、`expires_at=0`、`last_used_at=0`、`last_used_ip=''`、`created_at`）。`upgrade-rehearsal.sh` 用同一句 INSERT，但是打进临时库 `rh-postgres`，不是生产 | rc.41 起的具名管理令牌。库里只存 SHA-256 | 不要把 `nap_` 明文写进这张表或写进 git。这两个脚本都不会 `delete`。换令牌的步骤在 `deploy-token.sh` 注释里：先从 `secrets.env` 去掉 `NEWAPI_ADMIN_TOKEN` 再部署，最后**人工**删旧行。演练用的 INSERT 禁止对 `newapi-postgres-1` 执行 |
| `tokens` | **写**：`upgrade-prod.sh` 在删测试用户之前 `delete from tokens where user_id = <TEST_USER_ID>` | 清掉升级检查给 `aiprh…` 建的 API Key | 不要按用户名以外的条件删 Key，不要 `update tokens set status`。短剧下线脚本 `aid/stop-aid.sh` 会把用户 `aidrama` 的令牌 `status` 改成 2，那不是 D 的日常脚本，不要拿来改别的用户 |

`information_schema.tables` / `information_schema.columns` 只在 `deploy-token.sh` 和演练里读取（确认有 `user_access_tokens`、`users.oidc_id`），没有写入。

## 整库，不是单表

这些不是「改某一张表」，但会碰到上面全部表：

- `server/backup-hourly.sh`、`server/backup-daily.sh`、`upgrade-prod.sh`：`pg_dump -Fc` 只读导出。
- 回退：`upgrade-prod.sh` 注释里的 `pg_restore --clean --if-exists` 会清掉并重建整个 `new-api` 库。只对升级前那个 `pre-upgrade-*-token.pgdump` 使用。
- `server/restore-drill.sh`：生产库只做只读逐表计数；恢复发生在隔离的 `drill-postgres`。

## 同几张表上、不属于 D 脚本的写入

免得对着白名单漏看。这些不在 `platform/token/`，本清单不改它们：

| 位置 | 表 | 做什么 |
|---|---|---|
| `platform/ai/e2e_common.py` 的 `newapi_delete_user` | `tokens`、`users` | 删测试账号（`role < 10`，且拒绝 ID ≤ 1） |
| `platform/ai/wallet-e2e.py` | `users` | 测试里 `update users set quota / used_quota`。禁止对真实用户这么做 |
| `platform/ai/oidc-e2e.py` | `options`、`users` | 只读：注册开关和 `oidc_id` |
| `portal/park/.../NewApiDbClient.java` | `users` | 平台发 OIDC 授权码之前写 `oidc_id` |
| `aid/stop-aid.sh` | `tokens` | 停用用户 `aidrama` 的令牌 |

渠道密钥、用户密码、令牌明文如果出现在 `channels` 或别的列里，仓库脚本没有 SELECT 它们。`\d` 时不要把含密钥的列 `select` 到终端记录里。

## 待线上 `\dt` 核对

仓库没有一份 new-api 的建表脚本（不改 new-api 源码，表由镜像启动时迁移出来）。因此：

- 上面六张表的**存在**有脚本证据；`user_access_tokens` 在低于 rc.41 的库里不存在，`deploy-token.sh` 会因此退出。
- 用量日志、任务、兑换码、预扣费等表，D 的脚本没有点名。`\dt` 看到的其余表一律视为**不在本白名单**，D 的 shell 不要对它们 INSERT/UPDATE/DELETE。
- `channels` 除 `count(*)` 以外的列、`models` 除 `sync-model-meta.py` 用到的列以外，都标成待 `\d` 核对，不要按记忆补列名。

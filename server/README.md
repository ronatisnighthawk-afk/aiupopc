# 服务器上不属于某个应用的配置（123.57.78.74）

| 仓库路径 | 服务器路径 | 说明 |
|---|---|---|
| `edge/caddy/Caddyfile`、`compose.yaml` | `/opt/edge/caddy/` | 唯一公网入口（80/443），按域名反代；Caddyfile 是单文件挂载，改动要整体覆盖，不要 `sed -i` |
| `etc/cron.d-aiupopc-backup` | `/etc/cron.d/aiupopc-backup` | 每天 03:30 跑 `/opt/backups/backup-daily.sh`（脚本在 `server/backup-daily.sh`） |
| `edge/switch-domains.sh` | — | 10-10 域名从 duiyue 切到 aiupopc 时用的一次性脚本（写的是 10-25 三层拆分之前的目录），不要整体重跑 |
| `backup-hourly.sh`、`etc/cron.d-aiupopc-hourly` | `/opt/backups/`、`/etc/cron.d/aiupopc-hourly` | 每小时第 15 分钟备份平台库与 Token 库（保留 48 小时），随后调 `offsite-sync.sh` |
| `offsite-sync.sh` | `/opt/backups/` | 每日 / 每周 / 每小时备份逐个 AES-256 加密，rsync 到北京服务器 `aiupbak@39.107.190.228:`（rrsync 限定只能写 `/opt/offsite/aiupopc/backups`，只许本机连）；口令 `/root/.offsite-pass` |
| `healthcheck.sh`、`etc/cron.d-aiupopc-health` | `/opt/backups/`、`/etc/cron.d/aiupopc-health` | 每 2 分钟检查站点、容器、备份、磁盘内存，结果写 `https://aiupopc.cn/status.json`（云监控探测 `"ok": true`），状态变化记 `/opt/backups/health.log` |
| `restore-drill.sh` | `/opt/backups/` | 备份恢复演练（手动，建议每月一次）：解密一个 hourly 包和一个 daily 包，在 `--internal` 隔离网络里恢复平台库和 Token 库，和生产逐表比行数，再用备份的原密钥把两个后端各起一份验证，最后删掉全部临时容器与文件。用法和真实恢复步骤见 `docs/` 部署总结「十二、备份恢复」 |
| `edge/ops-gate.sh` | `/opt/edge/caddy/` | 网关门禁（共用运维账号 ops）：三个运营后台整站，模型聚合平台只罩管理页（10-26 起，`@community_token_admin_html`）；同时维护 api 站点块的开放规则（首页、价格页公开，注册跳 AI 平台，`POST /api/oauth/state` 给 AI 平台补跨域头）。口令只在服务器 `guards/ops-gate.txt`；`rotate` 换口令；可重复执行，原地写回、校验失败自动还原 |
| `etc/docker-daemon.json` | `/etc/docker/daemon.json` | 镜像加速与容器日志轮转（20m × 3） |
| `community-ui/`（`compose.yaml`、`deploy-ui.sh`、`releases/<release>/`） | `/opt/aiupopc-ui/` | 模型聚合平台控制台的皮肤层：nginx 反代 new-api 的页面，用 `sub_filter` 注入 `community.css`，并提供 `token-home.html`（首页，由 `platform/token/deploy-token.sh brand` 维护）。每个 release 一个目录，旧的留着回退。10-26 起用 `community-20261026-2a-v2`（钱包页隐藏兑换码输入，兑换码只在 AI 平台用）；上一个 `community-20261021-01a15483-v1` 原样入库。换 release：打包 `tar -czf community-ui.tgz -C server community-ui` 传到 `/tmp`，`bash /opt/aiupopc-ui/deploy-ui.sh <release>`（先在 edge 网络里校验 nginx 配置，再切挂载、重建容器；容器的 compose 项目名是 `aiupopc-community-ui`）。网关里 api 站点块的样式路由 10-26 起是通用的 `/aiupopc-ui/*`，换 release 不用再改 Caddyfile |

中文店面（2026-11-06）：`platform/token/` 的静态页由 `deploy-token.sh brand` 拷到 `/opt/edge/caddy/storefront`，并在 `api.aiupopc.cn` 里用 `file_server` 接管 GET/HEAD 的 `/`、`/quickstart`、`/terms`、`/privacy`、`/storefront.css`。第一次会给 Caddy 加上卷 `./storefront:/srv/storefront:ro` 并重建容器。`HomePageContent` 保持为空；`/pricing`、`/login`、控制台和 `/v1` 仍反代 new-api。步骤和回退见 `platform/token/README.md`。不要重跑 `edge/switch-domains.sh`（会把 api 站点块写回纯反代）。

`/opt/edge/caddy/guards/aigc.caddy`（旧的 Basic Auth 口令哈希）已不再使用，不入库。各应用的 `secrets.env`、`ACCESS.txt` 永远不入库。

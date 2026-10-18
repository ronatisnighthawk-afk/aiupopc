# 服务器上不属于某个应用的配置（123.57.78.74）

| 仓库路径 | 服务器路径 | 说明 |
|---|---|---|
| `edge/caddy/Caddyfile`、`compose.yaml` | `/opt/edge/caddy/` | 唯一公网入口（80/443），按域名反代；Caddyfile 是单文件挂载，改动要整体覆盖，不要 `sed -i` |
| `etc/cron.d-aiupopc-backup` | `/etc/cron.d/aiupopc-backup` | 每天 03:30 跑 `/opt/backups/backup-daily.sh`（脚本在 `park/deploy/backup-daily.sh`） |
| `etc/docker-daemon.json` | `/etc/docker/daemon.json` | 镜像加速与容器日志轮转（20m × 3） |

`/opt/edge/caddy/guards/aigc.caddy`（旧的 Basic Auth 口令哈希）已不再使用，不入库。各应用的 `secrets.env`、`ACCESS.txt` 永远不入库。

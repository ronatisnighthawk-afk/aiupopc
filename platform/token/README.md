# AIupOPC 模型聚合 · 中文店面

公开店面是一组静态页，挂在 `api.aiupopc.cn` 前面。new-api 的英文内核首页不动：`HomePageContent` 保持为空，控制台、价目、`/v1` 仍由 new-api 提供。

| 页面 | 上线后的地址 | 源文件 |
|---|---|---|
| 首页 | `https://api.aiupopc.cn/` | `token-home.html` |
| Quick Start | `https://api.aiupopc.cn/quickstart` | `quickstart.html` |
| 服务条款 | `https://api.aiupopc.cn/terms` | `terms.html` |
| 隐私说明 | `https://api.aiupopc.cn/privacy` | `privacy.html` |
| 样式 | `https://api.aiupopc.cn/storefront.css` | `storefront.css` |

首页按钮：立即接入、查看价目、Quick Start、登录控制台。价目指向现有 `/pricing`。登录、密钥（`/keys`）、余额（`/wallet`）、用量（`/usage-logs`）指向现有控制台。注册在 `https://ai.aiupopc.cn/register`，接入文档在 `https://ai.aiupopc.cn/docs`。

店面不写模型清单和价格。模型标识从价目页复制。

## 运维 F：怎么挂到 api.aiupopc.cn

在**发布窗口**里做。第一次会重建 Caddy 容器（公网 80/443 短暂中断），之后只是重载。C 会约 Linda 和运维 F。

服务器上的目录是 `/opt/aiupopc-platform/newapi`（本目录的部署副本）。先把本目录这些文件同步过去：`token-home.html`、`quickstart.html`、`terms.html`、`privacy.html`、`storefront.css`、`install-storefront.py`、`deploy-token.sh`、`newapi-brand.sql`。然后：

```bash
bash /opt/aiupopc-platform/newapi/deploy-token.sh brand
```

`brand` 会做四件事：

1. 再写一遍 `newapi-brand.sql`。其中 `HomePageContent` 仍是空字符串，**不会**把店面塞进 new-api 首页，也不会改控制台内核。
2. 把五个静态文件拷到 `/opt/edge/caddy/storefront/`（容器里是 `/srv/storefront`）。
3. 若 `/opt/edge/caddy/compose.yaml` 还没有 `./storefront:/srv/storefront:ro`，加上这一行。
4. 在 `api.aiupopc.cn` 的 `route` 里、兜底 `reverse_proxy newapi:3000` 之前，插入只匹配 GET/HEAD 的店面路由（标记 `aiupopc-storefront`）。`/pricing`、`/login`、`/console`、`/v1`、`/api` 不在其中。

校验不过会把 Caddyfile / compose.yaml 还原到刚才的 `.bak-*`。通过之后：compose 有变化就在 `/opt/edge/caddy` 执行 `docker compose up -d`（第一次挂卷，容器会重建）；只有 Caddyfile 变化则 `caddy reload`。

仓库里的 `server/edge/caddy/Caddyfile` 和 `compose.yaml` 与脚本插入的结果一致，对照用。生产以服务器上 brand 改过的文件为准。不要重跑 `server/edge/switch-domains.sh`，它会把 api 站点块写回「全部反代 new-api」。`ops-gate.sh` 不会删掉店面路由。

`community-ui` 里的旧 `token-home.html` 不再由 brand 覆盖。换肤层已停用，`HomePageContent` 也不引用它。

## 验收

- `https://api.aiupopc.cn/` 是中文店面，示例里有 `base_url="https://api.aiupopc.cn/v1"`。
- `https://api.aiupopc.cn/quickstart`、`/terms`、`/privacy` 可打开，页脚能进条款和隐私。
- `https://api.aiupopc.cn/pricing` 仍是原来的模型广场。
- `https://api.aiupopc.cn/login` 仍是 new-api 登录；`/v1` 请求不受影响（店面只接 GET/HEAD 的页面路径）。
- `POST /api/status` 或现有健康检查仍打到 new-api。

## 回退

用 brand 留下的 `Caddyfile.bak-*` 覆盖回 `/opt/edge/caddy/Caddyfile`，然后：

```bash
docker exec caddy-caddy-1 caddy reload --config /etc/caddy/Caddyfile --adapter caddyfile
```

若还要卸掉挂载，删掉 compose 里的 `storefront` 那一行，再在 `/opt/edge/caddy` 执行 `docker compose up -d`。静态文件留在 `/opt/edge/caddy/storefront/` 不影响回退后的反代。

## 改文案

改本目录的 HTML / CSS，同步到服务器后再跑一次 `deploy-token.sh brand`。文件内容变了、路由没变时，不需要重建容器；带 `no-cache` 的响应会直接读新文件。

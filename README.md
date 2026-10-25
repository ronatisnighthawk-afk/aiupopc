# AIupOPC

AI+OPC 社区综合服务平台（To-G），线上地址 https://aiupopc.cn ，服务器 123.57.78.74。

分层（2026-10-25）：**门户是门户，平台是平台**。园区/政府版和校园版只在门户层区分；平台层（公共 AI 平台、Token 超市、
AIGC 创作工作室）两版共用，各自部署、密钥归平台层，门户只拿调用密钥。以后单一功能的小工具另放工具层（目前没有）。

| 层 | 目录 | 内容 | 服务器目录 |
|---|---|---|---|
| 门户 | `portal/park/` | 园区/政府版：RuoYi-Vue-Plus 后端、plus-ui 运营后台、portal-web 门户；`deploy/` 部署与测试脚本 | `/opt/aiupopc` |
| 门户 | `portal/campus/` | 校园版：`ruoyi/` 后端、后台、门户；`deploy/` 部署脚本 | `/opt/aiupopc-campus` |
| 门户 | `portal/home/` | 品牌首页 aiupopc.cn | `/opt/aiupopc-home` |
| 平台 | `platform/ai/` | 公共 AI 平台 ai.aiupopc.cn / ai-ops.aiupopc.cn 的编排与部署（代码与园区版同源，构建时取 `portal/park/` 的源码）；AI 办公产品目录、端到端测试 | `/opt/aiupopc-platform/ruoyi` |
| 平台 | `platform/token/` | Token 超市（new-api）编排与部署、`pricing/` 自动定价 | `/opt/aiupopc-platform/newapi`、`pricing` |
| 平台 | `platform/aigc/` | AIGC 创作工作室（`aigc-studio/` 源码、编排与部署） | `/opt/aiupopc-platform/aigc` |
| 运维 | `server/` | 网关 Caddy、每日备份、定时任务等全服务器配置 | `/opt/edge/caddy`、`/opt/backups` |
| 归档 | `aid/` | AI 短剧工坊（AID Studio）的容器化构建与补丁，2026-10-11 起已关停 | — |
| 文档 | `docs/` | 部署与平台总结（不含任何密码） | — |

密钥、密码、ACCESS.txt 只存在服务器 `/opt/*/secrets.env`，不入库。部署方式见 `docs/`。

上游基线（便于日后对照升级）：`portal/park/RuoYi-Vue-Plus` 基于 dromara/RuoYi-Vue-Plus 提交 4d1448b，`portal/park/plus-ui` 基于 JavaLionLi/plus-ui 提交 259325b；两者原来的 .git 记录保存在 `C:\Users\huawei\AIupOPC-upstream-git\`，不入库。

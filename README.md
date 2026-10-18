# AIupOPC

AI+OPC 社区综合服务平台（To-G），线上地址 https://aiupopc.cn ，服务器 123.57.78.74。

| 目录 | 内容 |
|---|---|
| `park/` | 园区/政府版：RuoYi-Vue-Plus 后端、plus-ui 运营后台、portal-web 门户；`aigc-studio/` AIGC 创作平台（两版共用）；`aiupopc-home/` 品牌首页；`deploy/` 部署与测试脚本 |
| `campus/` | 校园版：`ruoyi/` 后端、后台、门户；`deploy/` 部署脚本 |
| `aid/` | AI 短剧工坊（AID Studio）的容器化构建与补丁，2026-10-11 起已关停 |
| `docs/` | 部署与平台总结（不含任何密码） |

密钥、密码、ACCESS.txt 只存在服务器 `/opt/*/secrets.env`，不入库。部署方式见 `docs/`。

上游基线（便于日后对照升级）：`park/RuoYi-Vue-Plus` 基于 dromara/RuoYi-Vue-Plus 提交 4d1448b，`park/plus-ui` 基于 JavaLionLi/plus-ui 提交 259325b；两者原来的 .git 记录保存在 `C:\Users\huawei\AIupOPC-upstream-git\`，不入库。

# `/portal/internal` 契约

对照日期：2026-11-04。

- 服务端：`portal/park/RuoYi-Vue-Plus/ruoyi-modules/ruoyi-portal/src/main/java/org/dromara/portal/controller/PortalPlatformInternalController.java`，`@RequestMapping("/portal/internal")`，`@SaIgnore`（不走门户登录）。
- 客户端：同模块 `platform/PlatformClient.java`。园区版、校园版在配了 `portal.platform.base-url` 时 `isRemote()` 为 true，经这里转发；公共 AI 平台不配 base-url，在本地处理。
- 校园副本的这两个类与园区树当前一致。

## 鉴权与传输

| 项 | 约定 |
|---|---|
| 请求头 | `X-Platform-Client`、`X-Platform-Secret`（常量 `PlatformClient.CLIENT_HEADER` / `SECRET_HEADER`） |
| 允许的调用方 | `portal.platform.client-secrets`，形如 `park=密钥,edu=密钥`。头里的 client 必须是这张表的键，当前就是 `park` 或 `edu` |
| 比对 | 密钥按 UTF-8 字节做 `MessageDigest.isEqual`。缺失、未知 client、密钥不对都抛 `ServiceException("未授权的调用方", 403)` |
| 客户端对 401 / 403 | `PlatformClient.call` 看到响应 `code` 为 `"401"` 或 `"403"` 时只记日志，对用户返回「AI 平台暂时无法访问，请联系平台运营」。其他非 `"200"` 把平台的 `msg` 原样抛出 |
| 超时 | connect 3 秒，read 30 秒（`SimpleClientHttpRequestFactory`） |
| 对外 | 控制器说明写明：前台和运营后台的 nginx 都不转发 `/portal/internal/`。只在内网由门户后端调用 |
| 成功包 | `code` 为 `"200"` 时客户端取 `data` |

配了 base-url 却缺 `portal.platform.client` 或 `portal.platform.secret` 时，门户进程启动失败。

## 端点

调用方名称（`park` / `edu`）一律取自请求头，不从 body 里认。

| 方法 | 路径 | 查询 / Body | `data` | 门户侧调用点 |
|---|---|---|---|---|
| POST | `/sso/exchange` | body：`ticket` | `platformUserId`、`userName`、`nickName`、`phone` | `PortalCentralAuthService` |
| GET | `/account` | `platformUserId`（必填） | `newapiUserId`、`username`、`tokenKey`。没有开户则当场开通 | `PortalCentralAuthService` |
| POST | `/office/lead` | 查询：`extUserId`（必填）、`sourceHost`（最长 100）、`platformUserId`（可空）。body：`PortalOfficeLeadBo`（`AddGroup`） | 空。失败 `msg` 为「提交失败」 | `PortalOfficeLeadServiceImpl` |
| GET | `/office/lead/list` | `extUserId`（必填），`pageNum` / `pageSize` | `PageResult<PortalOfficeLeadVo>` | 同上 |
| POST | `/compute/apply` | 查询同 office/lead。body：`PortalComputeApplyBo`（`AddGroup`） | 空。失败「提交失败」 | `PortalComputeApplyServiceImpl` |
| GET | `/compute/apply/list` | `extUserId`（必填），分页 | `PageResult<PortalComputeApplyVo>` | 同上 |
| POST | `/compute/apply/{applyId}/cancel` | 路径 `applyId`；查询 `extUserId`（必填）。body 为 `{}` | 空 | 同上 |
| POST | `/redeem` | body：`code`（必填，最长 40）、`extUserId`、`userName`（最长 100）、`newapiUserId` | `amount`（充进该 `newapiUserId` 的额度）。成功 `msg` 为「兑换成功」 | `PortalRedeemServiceImpl` |
| GET | `/redeem/list` | `extUserId`（必填），分页 | `PageResult<PortalRedeemCodeVo>` | 同上 |
| POST | `/apply/sync` | body：`SummaryBody`，见下节 | `note`（发券说明，可空）、`retry`（true 时门户保留未推送，稍后重推） | `PortalApplySync` |
| POST | `/site/members` | body：数组，元素含 `platformUserId`、`extUserId`。超过 1000 条直接失败：「一次最多 1000 条」 | 实际记下的条数（整数）。没有 `platformUserId` 的元素跳过 | `PortalApplySync.pushMembers`（每批 500，低于上限） |
| GET | `/message/unread` | `platformUserId`（必填） | `{count}` | `PortalMessageController` |

`/sso/exchange` 会消费票据（一次性）。票据不存在、已用过，或票据上的 `target` 不是当前调用方，都返回同一句「登录票据已过期，请重新登录」。成功时顺手 `touchMembers`，记下这个平台用户进入过调用方门户。

`/account` 在 `platformUserId` 对应用户不存在或已停用时失败：「账号不存在或已停用」。

### 咨询 body（`PortalOfficeLeadBo`，AddGroup）

必填：`productId`、`leadType`（`1` 试用 / `2` 采购）、`companyName`（≤100）、`contactName`（≤50）、`contactPhone`（6–20 位，数字、`+`、`-`、空格）。可选：`seats`（1–100000）、`message`（≤500）、`refCode`（≤32，不存在或已停用的推广编码会被忽略）。

### 算力申请 body（`PortalComputeApplyBo`，AddGroup）

必填：`computeId`、`companyName`（≤100）、`contactName`（≤50）、`contactPhone`（同上）、`quantity`（1–999）、`durationMonths`（1–60）。可选：`purpose`（≤500）。

### 兑换

`code` 在服务里归一成 16 位字母和数字；大小写、空格、短横线都可以。不存在、已使用、已作废、已过期都是业务失败，`msg` 会原样回到门户用户。

## 申请摘要 `POST /apply/sync`

类型是 `IPortalApplyCenterService.SummaryBody`：

| 字段 | 说明 |
|---|---|
| `kind` | 只接受 `settle`、`student` |
| `extApplyId` | 门户里的申请 ID，必填 |
| `extUserId` | 门户里的用户 ID |
| `platformUserId` | 统一认证关联了才有；有则同时写入 `portal_user_site` |
| `title` / `applicant` / `contactPhone` | 截断到 200 / 100 / 20 |
| `status` | `0` 待审核，`1` 已通过，`2` 已驳回，`3` 已取消 |
| `auditRemark` | 截断到 500 |
| `submitTime` / `auditTime` | `yyyy-MM-dd HH:mm:ss` |

`kind`、`extApplyId`、`status` 任一不合法：失败「申请摘要不完整」。

幂等键是表 `portal_apply_summary` 的 `uk_apply_summary (source, apply_kind, ext_apply_id)`。`source` 是请求头里的调用方，不是 body 字段。已有行则更新，没有则插入。

`status=1` 时按 `source + "_" + kind` 自动发券（`park_settle`、`edu_settle`、`edu_student`）。同一规则对同一份申请只发一次。发券失败且说明以 `[retry]` 开头时，`retry=true`，`note` 去掉这个前缀。审核结果相对上次有变化才通知；同一次审核重推不重复通知。

门户推送侧：`PortalApplySync` 在平台不可达时不影响门户自己的审核，记为未推送，下次补推。平台自己（没有 base-url）不推，`push` 返回 null。

## 不在本契约里

AIGC 展厅同步走 `POST /portal/open/sso/work`，密钥是 `X-Sso-Secret`，不是这里的平台密钥。见 `docs/portal_work-AIGC同步契约.md`。

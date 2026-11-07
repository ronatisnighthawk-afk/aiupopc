# portal_work AIGC 同步契约

对照日期：2026-11-04。权威树是 `portal/park`。写库入口是 SSO 开放接口，不是 `/portal/internal/**`。

锚点：

- `portal/park/.../controller/PortalSsoController.java` 的 `syncWork`、`member`
- `portal/park/.../service/impl/PortalWorkServiceImpl.java` 的 `syncAigcWork`
- AIGC 调用方：`platform/aigc/aigc-studio/app/portal.py`、`app/main.py` 的 `_sync_showroom`
- 表结构：`portal/park/RuoYi-Vue-Plus/script/sql/portal-campus.sql`（`portal_work` 基表），`script/sql/portal-wallet.sql`（补 `source` / `source_ref` / `cover_url` / `media_url` 和唯一键）
- 回归：`platform/ai/showroom-e2e.py`

校园副本的 `syncWork` / `syncAigcWork` 与园区树相同。两边的差异只在作者展示：园区用入驻标识（`IPortalOpcApplyService`），校园用学生认证标识（`IPortalStudentAuthService`），不改变同步字段和幂等。

## 调用方向

| 方向 | 路径 | 说明 |
|---|---|---|
| AIGC → 园区或校园门户 | `POST {portal_api}/portal/open/sso/work` | 审核通过后公开到展厅，或撤回 / 撤下时下架。`portal.py` 的 `sync_work` |
| AIGC → 门户 | `POST {portal_api}/portal/open/sso/member` | 发布前确认作者在该门户有账号。`portal.py` 的 `member` |
| 公共 AI 平台 → AIGC | `GET {portal.aigc.internal-url}/api/internal/works?uid=u:{platformUserId}&limit=` | 「我的作品」只读。`AigcClient.works`，默认上限由调用方传入（钱包接口传 60） |

`{portal_api}` 在 AIGC 侧是该版本的 `PARK_PORTAL_API` 或 `EDU_PORTAL_API`（兼容旧变量 `PORTAL_API`）。

## 鉴权

写展厅和查成员用的请求头是 `X-Sso-Secret`，等于**该门户**的 `portal.sso.secret`。

AIGC 按版本取密钥：园区 `PARK_SSO_SECRET`，校园 `EDU_SSO_SECRET`（`config.py` 里 `PORTALS[edition].sso_secret`）。比对同样是 UTF-8 字节的 `MessageDigest.isEqual`。密钥未配置、头缺失或不匹配时，门户返回业务失败「无权调用」（不是 `/portal/internal` 那条 403）。

反向的「我的作品」用的是**公共 AI 平台**的 `portal.sso.secret`。AIGC 把它放在 `AI_SSO_SECRET`（`PORTALS["ai"]`），不对则 HTTP 403「无权调用」。`uid` 必须是统一认证用户（`u:` 前缀），否则 400。

`AigcClient` 超时：connect 3 秒，read 15 秒。AIGC 调门户的 httpx 超时是 30 秒。

## Body（全当字符串）

`syncWork` 的参数类型是 `Map<String, String>`。AIGC 在 `_sync_showroom` 里把每个值都 `str()` 之后再 POST。

| 字段 | 必填 | 说明 |
|---|---|---|
| `action` | 否，默认 `publish` | `publish` 公开；`withdraw` 下架。其他值按 publish 处理 |
| `jobId` | 是 | 写入 `source_ref`，和 `source='aigc'` 一起做幂等键。空白则失败「作品编号不能为空」 |
| `platformUserId` 或 `userId` | publish 时作者必须能解析 | 见下一节。withdraw 允许作者解析失败 |
| `title` | 否 | 空则用提示词前 30 字（更长加「…」），再空则用「AIGC 视频作品」。最终标题截到 60 |
| `prompt` | 否 | 放进说明。说明另加「本作品由 AIupOPC AIGC 创作平台使用 AI 生成（{modeLabel}）。」，整段截到 2000 |
| `modeLabel` | 否 | 创作方式。空则说明里的方式写成「视频生成」。标签为「AI 生成」或「AI 生成,{modeLabel}」，截到 120 |
| `pageUrl` | 否 | 非空则必须是 `http://` 或 `https://`（`PortalTextUtils.isHttpUrl`：`^https?://[^\s<>"']+$`）。写入 `link_url`，截到 500 |
| `coverUrl` / `mediaUrl` | 否 | 同样的 URL 规则，各截到 500 |
| `note` | withdraw 时用 | 下架原因。空则「已在 AIGC 创作平台撤回发布」。门户截到 500。AIGC 当前先截到 200 再发送 |

非法 URL 失败文案是「作品地址不正确」。publish 时作者解析不到：「作者在本社区还没有账号，请先登录一次社区门户再发布」。

成功时 `data.workId` 是字符串。withdraw 时库里没有对应行，`workId` 为 null，仍然是成功响应。

## 作者怎么认

`resolveAuthor`：

1. `platformUserId` 若匹配 `^[0-9]{1,20}$`，就只用它，不再回退到 `userId`。公共 AI 平台（`centralAuth.isCenter()`）要求这个 ID 的用户存在；园区 / 校园用 `localUserIdOf` 找本站关联账号。
2. 否则用 `userId`，同样必须是 1–20 位数字，且本站用户存在。

AIGC `_author_ref`：统一认证用户传 `platformUserId`（`u:{id}` 冒号后的数字）；老账号传该门户的 `userId`。

`POST /portal/open/sso/member` 用同一套解析。成功体是 `member`（是否有账号）和 `userId`（本站用户 ID 字符串，没有则为 null）。

## 幂等与落库

查找条件：`source = 'aigc'` 且 `source_ref = jobId`。库上的唯一键是 `portal-wallet.sql` 里的 `uk_portal_work_source (source, source_ref)`。

| 动作 | 没有旧行 | 已有旧行 |
|---|---|---|
| `publish` | insert。`create_by` 为解析出的本站用户，`view_count=0`，`sort=99` | `updateById`，不改 `create_by` |
| `withdraw` | 不插行，返回 null | `audit_status=3`，写审核意见和 `audit_time`，返回原 `workId` |

publish 固定：

- `work_type = "1"`（短视频）
- `audit_status = "1"`（已通过），意见「AIGC 创作平台审核通过」
- `source = "aigc"`

公开展厅只列出 `audit_status=1` 的行，所以下架后从前台消失。来源为 `aigc` 的作品，成员不能在门户里改或删，提示回到 AIGC「我的作品」。

## 失败后 AIGC 怎么记

门户返回非 `code=200`（密钥错、作者无法解析、`jobId` 空、URL 非法、连接失败）时，AIGC 把该作品记为 `showroom_status=failed`，`showroom_error` 截到 300，并在进程启动和管理员「重新同步」时补推（`portal.py` 的 `PortalError`，`main.py` 的 `_sync_showroom`）。

门户成功时：`publish` → `synced`，`withdraw` → `withdrawn`，并记下返回的 `workId`（`showroom_work_id`）。withdraw 时门户给的 `workId` 为 null，AIGC 保留原来的 `showroom_work_id`。

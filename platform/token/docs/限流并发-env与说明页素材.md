# 限流、并发：环境项与配额说明页素材

在 `常用模型并发配额.md` 上往下写。那份文档的结论仍然成立，这里不改它：**仓库没有给常用模型写默认并发上限**，也没有 RPM、TPM 数字。线上是多少，只读核对运行中的 new-api，不能从仓库推断。

`常用模型并发配额.md` 在 [PR #4](https://github.com/ronatisnighthawk-afk/aiupopc/pull/4)（分支 `cursor/media-pricing-ops-docs-69ea`），撰写时还没进 `main`。本文自己带齐只读步骤，合入后两份放在同一目录 `platform/token/docs/`。

镜像标签以 `platform/token/compose.yaml` 为准：`calciumion/new-api:${NEW_API_VERSION:-v1.0.0-rc.46}`。下面凡是写「rc.46 源码默认」的，都是该标签对应的公开源码（QuantumNous/new-api `v1.0.0-rc.46`）里的默认值。进程环境或 `options` 表可以覆盖。**这些默认值都标「待线上核对」。**

本文不改 `compose.yaml`、不改 `options`、不写密钥、不连生产。

## 仓库里已经能确定的

| 位置 | 和限流的关系 |
|---|---|
| `platform/token/compose.yaml` 的 `new-api.environment` | 只设置了数据库、Redis、会话密钥、时区、`DEFAULT_LANGUAGE`、`ERROR_LOG_ENABLED`、`BATCH_UPDATE_ENABLED`、`NODE_NAME`。没有 `RATE_LIMIT`、并发、RPM、TPM |
| `platform/token/newapi-brand.sql` 写入的 `options` | 站名、Logo、`ServerAddress`、`HomePageContent`、`general_setting.docs_link`、`TopUpLink`、`UserUsableGroups`（只有 `default`）、`Footer`、`About`。没有限流键。`UserUsableGroups` 决定用户能选哪个分组，分组倍率是价钱，不是次数 |
| `platform/token/pricing/` | 只改模型价格，以及（Token 模型的）渠道模型列表。`newapi_pricing.py channels` 打印 `id`、`name`、`type`、`status`、`base_url`、`group`、`models`、`model_mapping`、`tag`、`priority`。没有并发列 |
| `docs/AIupOPC-部署与平台总结-2026-10-10.md` 第十一节 | 记过两处限流的当时结论：登录 / OIDC / `/api/oauth/state` 共用 `CRITICAL_RATE_LIMIT`（文档写默认 20 次 / 20 分钟，时长键 `CRITICAL_RATE_LIMIT_DURATION`）；管理接口另有 `GLOBAL_API_RATE_LIMIT`（文档写默认 180 秒 360 次）。一次一键登录算 2 次。平台给新用户开 Token 账号也要登录一次，按平台服务器自己的 IP 计。批量发券遇到 429 会等 60 秒再试。compose **没有**覆盖这些变量 |
| 厂商侧 RPM / 并发 | 不在本仓库。视频生成尤其低。大班集中用之前向厂商提额，不在 new-api 的 `group` 或 `priority` 里 |

用户余额（`users.quota`）是钱，不是并发。令牌的 `model_limits` 是这把 Key 允许哪些模型，也不是次数。

## rc.46 常见项（待线上核对）

分四层。调用模型走的是第 3 层；第 1、2 层用户在调 `/v1` 时碰不到。渠道上没有第 4 层那种「每模型并发」字段。

### 1. 进程环境（管理接口、登录、网页）

`common/init.go` 在启动时读取。仓库 compose 没设，所以没人在运行中的容器里加过的话，就是下表默认。待线上核对。

| 环境变量 | 源码默认 | 管什么 |
|---|---|---|
| `GLOBAL_API_RATE_LIMIT_ENABLE` | `true` | 是否限制 `/api` |
| `GLOBAL_API_RATE_LIMIT` | `360` | `/api` 在一个窗口内的次数 |
| `GLOBAL_API_RATE_LIMIT_DURATION` | `180`（秒） | 上面这个窗口。和部署文档「180 秒 360 次」一致。平台每小时记账、批量发券会碰到 |
| `GLOBAL_WEB_RATE_LIMIT_ENABLE` | `true` | 是否限制控制台页面 |
| `GLOBAL_WEB_RATE_LIMIT` | `120` | 页面窗口内次数 |
| `GLOBAL_WEB_RATE_LIMIT_DURATION` | `180`（秒） | 页面窗口 |
| `GLOBAL_STATIC_RATE_LIMIT_ENABLE` | `false` | 静态资源限流，默认关 |
| `GLOBAL_STATIC_RATE_LIMIT` | `1000` | 仅在上一行打开后生效 |
| `GLOBAL_STATIC_RATE_LIMIT_DURATION` | `180`（秒） | 同上 |
| `CRITICAL_RATE_LIMIT_ENABLE` | `true` | 是否限制登录、找回密码、`/api/oauth/state` 等 |
| `CRITICAL_RATE_LIMIT` | `20` | 窗口内次数。一次一键登录计 2 次 |
| `CRITICAL_RATE_LIMIT_DURATION` | `1200`（秒，20 分钟） | 和部署文档一致。按真实客户端 IP；new-api 信任内网代理，记 Caddy 转来的 IP |
| `SEARCH_RATE_LIMIT_ENABLE` | `true` | 搜索接口 |
| `SEARCH_RATE_LIMIT` | `10` | 搜索次数 |
| `SEARCH_RATE_LIMIT_DURATION` | `60`（秒） | 搜索窗口 |

超限时这几处返回 **HTTP 429**，带 `Retry-After`（内存限流时这个秒数是整个窗口，偏保守），响应体是空的。这不是模型调用的报错。

同一文件里还有会话条数（`USER_SESSION_ACTIVE_LIMIT` 等），限制的是登录会话，不是模型并发。待线上核对是否有人改过。不要为了配额说明页去改它们。

### 2. `options` 里的模型请求限流（这才是 `/v1` 调用）

键名来自 rc.46 的 `model/option.go`。品牌 SQL **没有**写这些键。源码变量默认是关的（`ModelRequestRateLimitEnabled = false`）。库里没有这些键时，模型调用不按这一层计数。待线上核对有没有人在后台打开。

| `options.key` | 源码默认 | 含义 |
|---|---|---|
| `ModelRequestRateLimitEnabled` | `false` | 总开关。关着时中间件直接放行 |
| `ModelRequestRateLimitDurationMinutes` | `1` | 窗口长度，单位是分钟，所以不一定是「每分钟」 |
| `ModelRequestRateLimitCount` | `0` | 窗口内**总请求**上限，含失败。`0` 表示不限制总数 |
| `ModelRequestRateLimitSuccessCount` | `1000` | 窗口内**成功请求**上限 |
| `ModelRequestRateLimitGroup` | `{}` | 按分组覆盖。JSON 形如 `{"default":[200,100]}`：数组第一项是总请求，第二项是成功请求。配了的分组按「用户 + 分组」单独计数；没配的分组共用该用户的全局计数 |

挂在 `/v1` 的 `ModelRequestRateLimit` 上（`GET /v1/models` 在这道中间件之前注册，不受它限制）。计数主体是**用户 id**，不是 Key。同一个账号换一把令牌，次数不增加。

打开之后，超限是 **HTTP 429**，正文是 OpenAI 风格的错误，中文（`DEFAULT_LANGUAGE=zh-CN`）为：

- 成功次数到顶：`您已达到请求数限制：{分钟}分钟内最多请求{次数}次`
- 总次数到顶：`您已达到总请求数限制：{分钟}分钟内最多请求{次数}次，包括失败次数，请检查您的请求是否正确`

rc.46 这层按**请求次数**计，不按 Token，也没有按模型拆开。说明页不要把它写成 TPM，也不要写成「每个模型每分钟 N 次」。

`GroupRatio`、`GroupGroupRatio` 是分组**价格**倍率，门户同步写进 `price_note` 的「未含分组倍率」指的就是这个。不要放进配额说明。

### 3. 渠道上容易被当成限流的字段

rc.46 `channels` 表有 `status`、`group`、`priority`、`weight`、`auto_ban`、`models`。没有 RPM、TPM、并发列。待线上核对：部署库若比这个标签多了列，以 `\d channels` 为准，仍然不要把 `priority` / `weight` 写成用户配额。

| 字段 | 实际作用 |
|---|---|
| `status` | `1` 启用，`2` 手动禁用，`3` 自动禁用。禁用后模型从价格页和门户上架名单里消失（下一轮同步）。这是可用，不是配额 |
| `group` | 模型出现在哪个分组。用户侧只有 `default` |
| `priority`、`weight` | 多渠道时怎么选路 |
| `auto_ban` | 失败后能不能把渠道自动标禁用。默认源码是开启。待线上核对 |
| `models` | 这个渠道对外的模型名。不在名单里就调不到 |

`key`、`other`、`setting`、`header_override`、`param_override` 里可能有上游密钥。只读核对**不要查这些列**。

### 4. 上游厂商

百炼控制台、火山方舟控制台上的 RPM、并发、排队，不在 new-api 的环境变量或 `options` 里。视频任务更容易先碰到厂商侧的排队。说明页用「服务繁忙」概括，不写具体路数，除非运维按下面的步骤在厂商控制台核对后另补一行数字。

## 配额说明页：给用户看的文案草稿

语气对齐接入文档：说清楚怎么调用、超了会怎样、怎么重试。不写价格，不写支付、发票、工单，不写尚未核对的具体次数。标题可用「调用配额」。

---

**调用配额**

平台按一段时间里的**请求次数**计算，不是按 Token 数量，也没有按模型公布「同时能开几路」。视频生成通常比对话更慢，提交之后用任务查询看结果，不要因为还没返回就立刻再提交一次。

当前账号下的令牌共用这一份额度。再建一把 Key，不会把次数变多。令牌的分组请保持「默认分组」。

**什么算超限**

调用接口返回 HTTP 429 时，就是这段时间里的请求太多了。页面或错误信息里会写明多久、多少次。常见两句：

- 「您已达到请求数限制：…分钟内最多请求…次」
- 「您已达到总请求数限制：…分钟内最多请求…次，包括失败次数」

失败的请求也会计入总次数。请先看清参数和模型标识是否正确，再重试。

余额不足、模型标识写错、模型不在模型广场里，都不是配额问题。模型以模型广场当前列表为准。

登录过于频繁是另一回事（同一网络短时间里多次登录会被暂时拦住），和模型调用的额度无关。

**建议重试**

1. 响应头里若有 `Retry-After`，等够里面的秒数再发下一次。
2. 没有这个头时，先等一会儿再试，每次多等一些，不要在同一秒把刚才失败的请求原样再打一遍。
3. 视频、图片任务：确认提交已经返回任务编号后，去查任务状态，不要重复提交同一条。
4. 仍然 429：把并发降下来，或换一个时间段。换 Key、换分组不能提高同一账号的次数。

厂商侧若在排队，表现同样可能是稍后再试。这时也按上面的间隔重试，不要同时把线程数再加大。

充值和账单在 AI 平台「我的 → 钱包与券」。本页不办理支付、发票和工单。

---

草稿里的两句 429 原文，是 rc.46 在开关打开、且窗口用「分钟」时的句式。若线上 `ModelRequestRateLimitEnabled` 仍是关的，说明页不要写成「平台已经限制了每分钟多少次」；保留「返回 429 就是请求太多」，把具体分钟数留空，等核对后再补。厂商并发数字同样等核对后再补，不要先写一个估计值。

## 运维只读核对

不要把密钥贴进工单或聊天。`options.value` 里有 OIDC 客户端密钥，**不要 `select *` 或 `select value` 把全表打出来**。下面点名的限流键是开关和次数，可以看。

容器名沿用现有部署：`newapi-new-api-1`、`newapi-postgres-1`。若名称不同，先 `docker ps` 看 compose 项目 `newapi`。

1. 进程环境里有没有覆盖限流（没有输出就是没设，沿用镜像默认，待线上核对默认是否仍是上表）：

```bash
docker exec newapi-new-api-1 env | awk -F= '/RATE_LIMIT|CONCUR|USER_SESSION/'
```

2. 模型请求限流的键和值（只读这几行）：

```bash
docker exec -i newapi-postgres-1 psql -U newapi -d new-api -c \
  "select key, value from options where key in (
     'ModelRequestRateLimitEnabled',
     'ModelRequestRateLimitCount',
     'ModelRequestRateLimitDurationMinutes',
     'ModelRequestRateLimitSuccessCount',
     'ModelRequestRateLimitGroup',
     'UserUsableGroups'
   ) order by key"
```

没有行，就表示还是源码默认：模型请求限流关着，用户可选分组以品牌 SQL 为准（只有 `default`）。`ModelRequestRateLimitEnabled` 为 `false` 时，说明页不要写具体 RPM。

3. 渠道的状态、分组、优先级、权重。不查密钥列：

```bash
docker exec -i newapi-postgres-1 psql -U newapi -d new-api -c \
  "select id, name, type, status, \"group\", priority, weight, auto_ban from channels order by id"
```

`status` 不是 `1` 的渠道，上面的模型不应再出现在匿名 `GET /api/pricing` 里。列对不上时先 `\d channels`，确认没有密钥列再加字段。

4. 管理接口看渠道，令牌从 `/opt/aiupopc-platform/secrets.env` 读，命令本身不打印令牌：

```bash
cd /opt/aiupopc-platform/pricing
python3 newapi_pricing.py channels
```

5. 管理后台仍过网关门禁（账号在服务器 `/opt/edge/caddy/guards/ops-gate.txt`，不要抄进文档）。系统设置里找「速率限制」：总开关、窗口分钟、总次数、成功次数、分组 JSON。渠道编辑页上看状态、分组、优先级、权重。路由在 `server/edge/ops-gate.sh` 的 `@community_token_admin_html`。

6. 厂商控制台的 RPM / 并发只在厂商后台看。核对到的数字另记一笔再补进说明页，不要写回 `compose.yaml` 冒充平台配额。

核对完若要放宽登录限流，部署文档写的做法是在 `compose.yaml` 给 `new-api` 加环境变量再跑 `deploy-token.sh`。那是另一次变更。本文不代做。

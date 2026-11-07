# 客户日/月「入账+消耗」CSV 导出（契约）

对标 apiin1 商用 MVP。平台后端 A。口径以本文为准（PR #6 先落了文档；本实现在其列上增加 `credit_topup_yuan`）。

## 目标

运营按**平台用户**导出一段时间内的入账与消耗汇总（日或月），给企业客户对账。不做在线支付/发票。

## 数据口径

| 指标 | 来源 | 说明 |
|------|------|------|
| 入账·兑换 | `portal_redeem_code` 已使用（status=1，按 used_time）的 amount | 元。`used_source` 为空时 `used_by` 就是平台用户；非空时经 `portal_user_site`（site + ext_user_id）映射到平台 user_id，映射不上的不计入 |
| 入账·发券 | `portal_voucher_log` event=`issue` | 金额取 log.amount（元） |
| 入账·在线充值 | new-api `top_ups` status=`success`（按 complete_time，上海时区） | 能用 `portal.newapi.db-url` 只读时并入；拿不到订单则该列为 0，导出不失败。Stripe 的 money 按 `portal.newapi.usd-to-cny` 折人民币，其他渠道的 money 按人民币实付；余额支付（balance）不算新入账。new-api 用户经 `portal_newapi_account` 映射，映射不上的跳过 |
| 消耗 | `portal_voucher_log` event=`use`（模型券摊销）+ `deduct`（算力券抵扣） | 金额取 log.amount（元）。作废 `void` 不计入 |

`credit_yuan` = 兑换 + 发券 + 在线充值。`consume_yuan` = use + deduct。

日汇总：按 `DATE(create_time/used_time)`（在线充值按 complete_time 的上海日期）聚合。
月汇总：按 `yyyy-MM` 聚合。

## 接口

- `GET /portal/wallet/ledger/export`
- 权限：`portal:wallet:export`（管理端，菜单挂在「券补报表」下）
- 参数：
  - `userId`（可选；空=全量）
  - `grain`：`day` \| `month`
  - `from` / `to`：`yyyy-MM-dd`（含），跨度日≤93、月≤12
- 响应：CSV，`ledger-{grain}-{from}_{to}.csv`，UTF-8 BOM，CRLF
- 列：`user_id,period,credit_yuan,consume_yuan,credit_redeem_yuan,credit_voucher_yuan,credit_topup_yuan,consume_use_yuan,consume_deduct_yuan`
- 金额四位小数。没有发生额的用户/周期不出现
- 全量导出：单次最多 5 万行；超出业务码 400，提示缩小范围。日期、grain 不合法同样 400

## 不做

实时推送报表、多币种展示、发票、客户自助下载门户（仅管理端）。plus-ui 导出按钮留给前端 C。

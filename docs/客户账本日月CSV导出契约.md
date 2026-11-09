# 客户日/月「入账+消耗」CSV 导出（契约）

对标 apiin1 商用 MVP。平台后端 A。

本文件只对齐口径。Java 不在本周可先合的改动里，等 `2026-11-07 14:00` wallet-e2e 专窗之后再实现。

## 目标

运营按**平台用户**导出一段时间内的入账与消耗汇总（日或月），给企业客户对账。不做在线支付/发票。

## 数据口径

| 指标 | 来源 | 说明 |
|------|------|------|
| 入账 | `portal_redeem_code` 已使用（按 used_time）换算金额 + `portal_voucher_log` event=`issue` | 兑换充值 + 发券入账（元） |
| 消耗 | `portal_voucher_log` event=`use`（模型券摊销）+ `deduct`（算力券抵扣） | 金额取 log.amount（元） |
| 用户 | 平台 `user_id`；兑换若 `used_source` 非空需映射到 platform_user_id（能映射才计入；否则单独「未关联」行可选，本周可先跳过未关联） |

日汇总：按 `DATE(create_time/used_time)` 聚合。  
月汇总：按 `DATE_FORMAT(..., '%Y-%m')` 聚合。

## 接口

- `GET /portal/wallet/ledger/export`
- 权限：`portal:wallet:export`（管理端）
- 参数：
  - `userId`（可选；空=全量，上限保护见下）
  - `grain`：`day` \| `month`
  - `from` / `to`：`yyyy-MM-dd`（含），跨度日≤93、月≤12
- 响应：CSV，`ledger-{grain}-{from}_{to}.csv`
- 列：`user_id,period,credit_yuan,consume_yuan,credit_redeem_yuan,credit_voucher_yuan,consume_use_yuan,consume_deduct_yuan`
- 全量导出：单次最多 5 万行；超出返回 400 提示缩小范围

## 实现节奏

1. 本周：本契约对齐（只提交文档，不写 Java）
2. `2026-11-07 14:00` wallet-e2e 专窗之后合入实现（避免与当日铃铛/2B 窗口抢）
3. plus-ui 导出入口归前端 C，接口就绪后对接

## 验收

1. 指定用户、日粒度，CSV 入账/消耗与库内抽样一致
2. 月粒度同上
3. 无支付/发票字段

## 不做

实时推送报表、多币种、发票、客户自助下载门户（本周仅管理端）

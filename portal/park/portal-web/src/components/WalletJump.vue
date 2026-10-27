<template>
  <div class="wallet-jump">
    <div class="wj-text">
      <b>钱包与券在 AI 平台「我的」</b>
      <p>
        一个账号、一个钱包：余额、模型券和算力券（含到期日）、兑换码充值、API 令牌和用量，以及审核结果、券到账这些消息，都在 AIupOPC AI 平台统一管理，社区和 AI 平台通用。
        先扣券、后扣余额，券到期没用完的部分作废。
      </p>
    </div>
    <div class="wj-links">
      <a :href="url('wallet')" target="_blank" rel="noopener" class="el-button el-button--primary">钱包与券 ↗</a>
      <a :href="url('dev')" target="_blank" rel="noopener" class="el-button">Token 与 API ↗</a>
      <a :href="url('usage')" target="_blank" rel="noopener" class="el-button">用量 ↗</a>
      <a :href="url('apply')" target="_blank" rel="noopener" class="el-button">我的申请 ↗</a>
      <a :href="url('messages')" target="_blank" rel="noopener" class="el-button">消息 ↗</a>
    </div>
  </div>
</template>

<script setup lang="ts">
import { site } from '@/config/site';

/** 统一认证下钱包相关都在账号中心（公共 AI 平台）的「我的」 */
const url = (tab: string) => `${site.authCentralUrl}/user?tab=${tab}`;
</script>

<style scoped>
.wallet-jump { display: grid; gap: 16px; padding: 20px; border: 1px solid var(--portal-border); border-radius: var(--portal-radius, 8px); background: var(--primary-soft); }
.wj-text b { font-size: 16px; }
.wj-text p { margin: 8px 0 0; font-size: 13px; line-height: 1.8; color: var(--portal-text-2); }
.wj-links { display: flex; flex-wrap: wrap; gap: 10px; }
.wj-links .el-button { margin-left: 0; text-decoration: none; }
@media (max-width: 640px) {
  .wallet-jump { padding: 16px; }
  .wj-links .el-button { flex: 1 1 calc(50% - 10px); min-height: 44px; }
}
</style>

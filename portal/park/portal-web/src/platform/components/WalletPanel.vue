<template>
  <div v-loading="loading" class="wallet">
    <div class="wallet-stats">
      <div class="w-stat w-stat--main">
        <span>可用余额</span>
        <b>¥{{ money(wallet?.balance) }}</b>
        <small v-if="wallet?.error" class="w-error">{{ wallet.error }}</small>
        <small v-else>其中模型券 ¥{{ money(wallet?.modelVoucherRemain) }}，先扣券、后扣余额</small>
      </div>
      <div class="w-stat">
        <span>模型券余额</span>
        <b>¥{{ money(wallet?.modelVoucherRemain) }}</b>
        <small>模型 API 与 AIGC 创作通用</small>
      </div>
      <div class="w-stat">
        <span>算力券余额</span>
        <b>¥{{ money(wallet?.computeVoucherRemain) }}</b>
        <small>申请算力时由运营审核抵扣</small>
      </div>
    </div>

    <p v-if="wallet?.expiring" class="w-expiring" role="status">
      「{{ wallet.expiring.voucherName }}」还剩 ¥{{ money(wallet.expiring.remainAmount) }}，{{ day(wallet.expiring.expireTime) }} 到期，到期没用完的部分会作废。
    </p>

    <RedeemCard purchase-to="/contact" class="w-redeem" @redeemed="load" />

    <section class="w-vouchers" aria-labelledby="voucher-title">
      <div class="w-head">
        <h3 id="voucher-title">我的券</h3>
        <div class="w-seg" role="group" aria-label="筛选券">
          <button type="button" :class="{ on: filter === 'available' }" :aria-pressed="filter === 'available'" @click="filter = 'available'">
            可用 {{ availableCount }}
          </button>
          <button type="button" :class="{ on: filter === 'all' }" :aria-pressed="filter === 'all'" @click="filter = 'all'">全部 {{ wallet?.vouchers.length || 0 }}</button>
        </div>
      </div>
      <div v-if="shown.length" class="w-list">
        <article v-for="item in shown" :key="item.voucherId" class="voucher" :class="{ 'voucher--off': item.status !== '0' }">
          <div class="v-main">
            <div class="v-title">
              <el-tag size="small" :type="item.voucherType === '2' ? 'warning' : 'primary'" effect="light">{{ typeLabel(item.voucherType) }}</el-tag>
              <b>{{ item.voucherName }}</b>
            </div>
            <p v-if="item.scopeNote" class="v-scope">{{ item.scopeNote }}</p>
            <p class="v-time">{{ day(item.createTime) }} 发放 · {{ item.status === '0' ? `${day(item.expireTime)} 到期` : statusLabel(item) }}</p>
          </div>
          <div class="v-amount">
            <b>¥{{ money(item.status === '0' ? item.remainAmount : 0) }}</b>
            <small>面值 ¥{{ money(item.amount) }}</small>
          </div>
        </article>
      </div>
      <el-empty v-else-if="!loading" :image-size="72" :description="filter === 'available' ? '没有可用的券' : '还没有券'">
        <p class="w-empty-hint">入驻园区、通过学生认证或参加平台活动时会发券，到账后显示在这里。</p>
      </el-empty>
      <p class="w-rule">
        说明：模型券到账后充进你的 Token 余额，调用模型、AIGC 创作时先扣券、后扣余额，同时有几张券时先扣快到期的；
        券到期没用完的部分作废。算力券不进 Token 余额，申请算力时由平台运营在审核时抵扣。兑换码充值的金额不过期。
      </p>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import RedeemCard from '@/components/RedeemCard.vue';
import { getMyWallet, type VoucherItem, type WalletInfo } from '../api';

const loading = ref(true);
const wallet = ref<WalletInfo | null>(null);
const filter = ref<'available' | 'all'>('available');

const availableCount = computed(() => (wallet.value?.vouchers || []).filter(v => v.status === '0').length);
const shown = computed(() => (wallet.value?.vouchers || []).filter(v => filter.value === 'all' || v.status === '0'));

const money = (value?: string | number | null) => {
  const n = Number(value || 0);
  return n >= 100 ? n.toFixed(0) : n.toFixed(2);
};
const day = (value?: string) => (value ? value.slice(0, 10) : '');
const typeLabel = (type: string) => (type === '2' ? '算力券' : '模型券');
const statusLabel = (item: VoucherItem) =>
  ({ '1': '已用完', '2': `${day(item.expireTime)} 已过期`, '3': '已作废' })[item.status] || '';

const load = async () => {
  loading.value = true;
  try {
    wallet.value = (await getMyWallet()).data;
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    loading.value = false;
  }
};

onMounted(load);
</script>

<style scoped>
.wallet { min-height: 200px; display: grid; gap: 18px; min-width: 0; }
.wallet-stats { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; }
.w-stat { display: flex; flex-direction: column; gap: 4px; min-width: 0; padding: 14px 16px; border-radius: 6px; border-left: 2px solid var(--portal-border); background: var(--surface-subtle, var(--c-soft)); }
.w-stat--main { border-left-color: var(--primary); }
.w-stat span { font-size: 13px; color: var(--portal-text-3); }
.w-stat b { font-size: 24px; font-weight: 600; font-variant-numeric: tabular-nums; color: var(--portal-text); }
.w-stat small { font-size: 12px; line-height: 1.6; color: var(--portal-text-3); overflow-wrap: anywhere; }
.w-error { color: var(--danger) !important; }
.w-expiring { margin: 0; padding: 10px 14px; border-radius: 6px; font-size: 13px; line-height: 1.7; color: #8a5a00; background: #fff6e5; }
.w-head { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 10px; margin-bottom: 12px; }
.w-head h3 { margin: 0; font-size: 16px; }
.w-seg { display: inline-flex; gap: 4px; padding: 3px; border-radius: 8px; background: var(--surface-subtle, #f2f4f7); }
.w-seg button { min-height: 32px; padding: 0 12px; border: 0; border-radius: 6px; font-size: 13px; color: var(--portal-text-2); background: transparent; cursor: pointer; }
.w-seg button.on { color: var(--portal-text); background: #fff; box-shadow: 0 1px 2px rgba(16, 24, 40, .08); }
.w-list { display: grid; gap: 10px; }
.voucher { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 14px 16px; border: 1px solid var(--portal-border); border-radius: 8px; background: #fff; min-width: 0; }
.voucher--off { opacity: .62; }
.v-main { min-width: 0; display: grid; gap: 4px; }
.v-title { display: flex; align-items: center; flex-wrap: wrap; gap: 8px; }
.v-title b { font-size: 15px; overflow-wrap: anywhere; }
.v-scope, .v-time { margin: 0; font-size: 12px; line-height: 1.6; color: var(--portal-text-3); overflow-wrap: anywhere; }
.v-amount { display: grid; justify-items: end; gap: 2px; flex-shrink: 0; }
.v-amount b { font-size: 20px; font-weight: 600; font-variant-numeric: tabular-nums; color: var(--primary); }
.v-amount small { font-size: 12px; color: var(--portal-text-3); }
.w-empty-hint { margin: 0; font-size: 13px; color: var(--portal-text-3); }
.w-rule { margin: 14px 0 0; font-size: 12px; line-height: 1.8; color: var(--portal-text-3); }
@media (max-width: 640px) {
  .wallet-stats { grid-template-columns: minmax(0, 1fr); }
  .voucher { align-items: flex-start; flex-direction: column; gap: 8px; }
  .v-amount { justify-items: start; }
}
</style>

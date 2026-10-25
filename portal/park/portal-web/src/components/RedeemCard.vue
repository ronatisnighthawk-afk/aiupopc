<template>
  <div class="redeem-card">
    <div class="redeem-head">
      <div>
        <b>兑换码充值</b>
        <p class="muted">输入兑换码，金额立即充进你的 Token 账号，按量扣费、不过期。</p>
      </div>
      <router-link v-if="purchaseTo" :to="purchaseTo" class="redeem-buy">没有兑换码？企业采购 →</router-link>
    </div>
    <div class="redeem-form">
      <el-input
        v-model="code"
        maxlength="40"
        placeholder="XXXX-XXXX-XXXX-XXXX"
        clearable
        class="redeem-input"
        @keyup.enter="submit"
      />
      <el-button type="primary" :loading="submitting" :disabled="!code.trim()" @click="submit">兑换</el-button>
    </div>

    <div v-if="records.length" class="redeem-records">
      <div class="records-title">兑换记录</div>
      <div v-for="item in records" :key="item.codeId" class="record">
        <span class="record-code">{{ item.code }}</span>
        <span class="record-amount">+{{ formatPrice(item.amount) }} 元</span>
        <span class="muted record-time">{{ item.usedTime }}</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus';
import { onMounted, ref } from 'vue';
import { listMyRedeems, type RedeemRecord, redeemCode } from '@/api/redeem';
import { formatPrice } from '@/utils/format';

/** purchaseTo：「企业采购」入口地址，不传就不显示 */
defineProps<{ purchaseTo?: string }>();
const emit = defineEmits<{ (e: 'redeemed'): void }>();

const code = ref('');
const submitting = ref(false);
const records = ref<RedeemRecord[]>([]);

const loadRecords = async () => {
  try {
    records.value = (await listMyRedeems({ pageNum: 1, pageSize: 10 })).data?.rows || [];
  } catch {
    // 记录加载失败不影响兑换
  }
};

const submit = async () => {
  if (!code.value.trim() || submitting.value) {
    return;
  }
  submitting.value = true;
  try {
    const { data } = await redeemCode(code.value.trim());
    code.value = '';
    const balance = data?.balance != null ? `，当前余额 ${formatPrice(data.balance)} 元` : '';
    ElMessageBox.alert(`已充值 ${formatPrice(data?.amount)} 元${balance}。`, '兑换成功', { type: 'success' }).catch(() => undefined);
    emit('redeemed');
    await loadRecords();
  } catch {
    // 错误信息（兑换码不存在、已使用等）已由请求工具提示
  } finally {
    submitting.value = false;
  }
};

onMounted(loadRecords);

defineExpose({ reload: loadRecords });
</script>

<style scoped>
.redeem-card {
  padding: 18px 20px;
  border: 1px solid var(--portal-border);
  border-radius: var(--portal-radius);
  background: var(--primary-soft);
}

.redeem-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  flex-wrap: wrap;
}

.redeem-head p {
  margin: 4px 0 0;
  font-size: 13px;
}

.redeem-buy {
  font-size: 14px;
  color: var(--primary);
  white-space: nowrap;
}

.redeem-form {
  margin-top: 14px;
  display: flex;
  gap: 10px;
}

.redeem-input {
  max-width: 360px;
}

.redeem-input :deep(input) {
  font-family: var(--portal-mono);
  letter-spacing: 0.5px;
}

.redeem-records {
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid var(--portal-border);
}

.records-title {
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 6px;
}

.record {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;
  padding: 6px 0;
  font-size: 13px;
}

.record-code {
  font-family: var(--portal-mono);
}

.record-amount {
  color: var(--success);
  font-weight: 600;
}

.record-time {
  margin-left: auto;
}

@media (max-width: 640px) {
  .redeem-input {
    max-width: none;
  }

  .record-time {
    margin-left: 0;
  }
}
</style>

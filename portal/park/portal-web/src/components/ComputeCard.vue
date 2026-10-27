<template>
  <div class="card card--lift compute-card">
    <div class="compute-head">
      <div class="compute-name">{{ compute.name }}</div>
      <div class="compute-badges">
        <span v-if="compute.isDomestic === 'Y'" class="badge badge--cn">国产化</span>
        <span v-if="compute.deployType" class="badge">{{ labelOf(deployTypes, compute.deployType) }}</span>
        <el-tag v-if="stock" :type="stock.type" size="small" effect="plain" round>{{ stock.label }}</el-tag>
      </div>
    </div>

    <div class="spec-grid">
      <div class="spec">
        <span>GPU</span>
        <b>{{ compute.gpuModel || '-' }}{{ compute.gpuCount ? ' × ' + compute.gpuCount : '' }}</b>
      </div>
      <div class="spec">
        <span>单卡显存</span>
        <b>{{ compute.gpuMemory || '-' }}</b>
      </div>
      <div class="spec">
        <span>CPU</span>
        <b>{{ compute.cpu || '-' }}</b>
      </div>
      <div class="spec">
        <span>内存</span>
        <b>{{ compute.memory || '-' }}</b>
      </div>
      <div class="spec">
        <span>存储</span>
        <b>{{ compute.storage || '-' }}</b>
      </div>
      <div class="spec">
        <span>最短租期</span>
        <b>{{ compute.minTerm || '-' }}</b>
      </div>
    </div>

    <!-- 手机上规格收成一行摘要，卡片高度减半 -->
    <p class="spec-line">{{ specLine }}</p>

    <p v-if="compute.description" class="compute-desc">{{ compute.description }}</p>

    <div class="compute-foot">
      <div class="compute-price">
        <template v-if="compute.price != null">
          <small>¥</small>
          <b>{{ formatPrice(compute.price) }}</b>
          <span class="muted">/{{ unitSuffix }}</span>
        </template>
        <span v-else class="price-ask">价格：咨询报价</span>
      </div>
      <el-button type="primary" :disabled="compute.stockStatus === '2'" @click="emit('apply', compute)">
        {{ compute.stockStatus === '2' ? '已售罄' : '在线申请' }}
      </el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import type { ComputeItem } from '@/api/portal';
import { deployTypes, labelOf, stockStatuses } from '@/constants/dicts';
import { formatPrice } from '@/utils/format';

const props = defineProps<{ compute: ComputeItem }>();
const emit = defineEmits<{ (e: 'apply', compute: ComputeItem): void }>();

const stock = computed(() => stockStatuses[props.compute.stockStatus]);
const unitSuffix = computed(() => (props.compute.priceUnit || '元/月').replace(/^元\//, ''));
const specLine = computed(() => {
  const c = props.compute;
  const gpu = c.gpuModel ? c.gpuModel + (c.gpuCount ? ' × ' + c.gpuCount : '') : '';
  return [gpu, c.gpuMemory && '显存 ' + c.gpuMemory, c.cpu, c.memory && '内存 ' + c.memory, c.storage, c.minTerm && '最短 ' + c.minTerm]
    .filter(Boolean)
    .join(' · ');
});
</script>

<style scoped>
.compute-card {
  height: 100%;
  padding: 22px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.compute-name {
  font-size: 17px;
  font-weight: 600;
}

.compute-badges {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
}

.badge {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 6px;
  background: #f1f5f9;
  color: var(--portal-text-2);
}

.badge--cn {
  background: var(--teal-soft);
  color: var(--brand-teal);
}

.spec-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  padding: 14px;
  border-radius: 10px;
  background: var(--surface-subtle);
}

.spec {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.spec span {
  font-size: 12px;
  color: var(--portal-text-3);
}

.spec b {
  font-size: 14px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.compute-desc {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--portal-text-2);
}

.compute-foot {
  margin-top: auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.compute-price {
  color: var(--c-primary);
}

.compute-price b {
  font-size: 24px;
  margin: 0 2px;
}

.compute-price .price-ask {
  font-size: 14px;
  color: var(--portal-text-2);
}

.spec-line {
  display: none;
}

@media (max-width: 640px) {
  .compute-card {
    padding: 16px;
    gap: 10px;
  }

  .spec-grid {
    display: none;
  }

  .spec-line {
    display: block;
    margin: 0;
    padding: 10px 12px;
    border-radius: 8px;
    background: var(--surface-subtle);
    font-size: 13px;
    line-height: 1.7;
  }

  .compute-desc {
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }

  .compute-foot {
    flex-wrap: wrap;
  }
}
</style>

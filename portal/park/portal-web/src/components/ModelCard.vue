<template>
  <div class="card card--lift model-card" role="button" tabindex="0" :aria-label="`查看 ${model.displayName || model.modelName} 详情`" @click="emit('detail', model)" @keydown.enter="emit('detail', model)" @keydown.space.prevent="emit('detail', model)">
    <div class="model-top">
      <img v-if="isImage(model.icon)" :src="model.icon" class="model-icon" alt="" />
      <div v-else class="model-icon model-icon--text" :style="{ background: colorOf(model.vendor || model.modelName) }">
        {{ initialOf(model.vendor || model.modelName) }}
      </div>
      <div class="model-title">
        <div class="model-name">{{ model.displayName || model.modelName }}</div>
        <div class="model-id">{{ model.modelName }}</div>
      </div>
    </div>

    <div class="model-meta">
      <span v-if="model.vendor" class="tag">{{ model.vendor }}</span>
      <span class="tag tag--type">{{ typeLabel }}</span>
      <span v-if="model.contextLength" class="tag tag--plain">{{ model.contextLength }}</span>
    </div>

    <p v-if="model.description" class="model-desc">{{ model.description }}</p>

    <div class="model-tags">
      <span v-for="tag in cardTags" :key="tag" class="mini-tag">{{ tag }}</span>
    </div>

    <div class="model-price">
      <template v-if="model.inputPrice != null">
        <span>输入 <b>{{ formatPrice(model.inputPrice) }}</b></span>
        <span v-if="model.outputPrice != null">输出 <b>{{ formatPrice(model.outputPrice) }}</b></span>
        <span class="muted" :title="tiered ? model.priceNote : undefined">{{ model.priceUnit }}<template v-if="tiered"> 起（阶梯价）</template></span>
      </template>
      <span v-else class="muted">{{ model.priceNote || '价格以页面公示为准' }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import type { ModelItem } from '@/api/portal';
import { labelOf, modelTypes, splitTags } from '@/constants/dicts';
import { colorOf, formatPrice, initialOf, isImage } from '@/utils/format';

const props = defineProps<{ model: ModelItem }>();
const emit = defineEmits<{ (e: 'detail', model: ModelItem): void }>();
/** 按输入长度或时段分档计价：卡片上显示的是最低档单价 */
const tiered = computed(() => (props.model.priceNote || '').startsWith('阶梯计价'));
const typeLabel = computed(() => labelOf(modelTypes, props.model.modelType) || '模型');
/** 标签里和类型、厂商重复的不再显示一遍 */
const cardTags = computed(() =>
  splitTags(props.model.tags)
    .filter(tag => tag !== typeLabel.value && tag !== props.model.vendor)
    .slice(0, 3)
);
</script>

<style scoped>
.model-card {
  height: 100%;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  cursor: pointer;
}

.model-top {
  display: flex;
  align-items: center;
  gap: 12px;
}

.model-icon {
  width: 44px;
  height: 44px;
  border-radius: 8px;
  object-fit: cover;
  flex-shrink: 0;
}

.model-icon--text {
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 18px;
  font-weight: 600;
}

.model-title {
  min-width: 0;
}

.model-name {
  font-size: 16px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.model-id {
  font-family: var(--portal-mono);
  font-size: 12px;
  color: var(--portal-text-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.model-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.tag--type {
  background: var(--primary-soft);
  color: var(--c-mint);
}

.tag--plain {
  background: #f1f5f9;
  color: var(--portal-text-2);
}

.model-desc {
  margin: 0;
  min-height: 42px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--portal-text-2);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.model-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  min-height: 22px;
}

.model-price {
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px solid var(--portal-border);
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 10px;
  font-size: 13px;
  color: var(--portal-text-2);
}

.model-price b {
  color: var(--c-primary);
  font-size: 15px;
}

/* 手机上收成紧凑的一行卡片：名称、标识、价格；简介和标签点开详情看 */
@media (max-width: 640px) {
  .model-card {
    padding: 14px 16px;
    gap: 8px;
  }

  .model-icon {
    width: 36px;
    height: 36px;
  }

  .model-icon--text {
    font-size: 15px;
  }

  .model-meta,
  .model-desc,
  .model-tags {
    display: none;
  }

  .model-price {
    padding-top: 0;
    border-top: none;
  }
}
</style>

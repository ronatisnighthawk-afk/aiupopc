<template>
  <div
    class="card card--lift office-card"
    role="button"
    tabindex="0"
    :aria-label="`查看 ${product.name} 详情`"
    @click="openDetail"
    @keydown.enter="openDetail"
  >
    <div class="office-top">
      <div class="office-icon" :style="{ background: colorOf(product.vendor || product.name) }">
        {{ initialOf(product.name) }}
      </div>
      <div class="office-title">
        <div class="office-name">
          {{ product.name }}
          <span v-if="product.isRecommend === 'Y'" class="badge-hot">推荐</span>
        </div>
        <div class="muted office-vendor">{{ product.vendor }} · {{ labelOf(officeCategories, product.category) }}</div>
      </div>
    </div>

    <p class="office-slogan">{{ product.slogan || product.description }}</p>

    <div class="office-tags">
      <span v-for="tag in splitTags(product.tags).slice(0, 4)" :key="tag" class="mini-tag">{{ tag }}</span>
    </div>

    <div class="office-foot" @click.stop>
      <el-button v-if="product.trialEnabled === 'Y'" type="primary" @click="emit('lead', product, '1')">申请试用</el-button>
      <el-button :type="product.trialEnabled === 'Y' ? 'default' : 'primary'" @click="emit('lead', product, '2')">
        采购咨询
      </el-button>
      <el-button link type="primary" class="detail-link" @click="openDetail">详情 →</el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router';
import { type OfficeProduct, officeCategories } from '@/api/office';
import { labelOf, splitTags } from '@/constants/dicts';
import { colorOf, initialOf } from '@/utils/format';

const props = defineProps<{ product: OfficeProduct }>();
const emit = defineEmits<{ (e: 'lead', product: OfficeProduct, leadType: string): void }>();
const router = useRouter();

const openDetail = () => router.push(`/office/${props.product.productId}`);
</script>

<style scoped>
.office-card {
  height: 100%;
  padding: 22px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  cursor: pointer;
}

.office-top {
  display: flex;
  align-items: center;
  gap: 14px;
}

.office-icon {
  width: 52px;
  height: 52px;
  border-radius: 12px;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 22px;
  font-weight: 700;
}

.office-title {
  min-width: 0;
}

.office-name {
  font-size: 18px;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.badge-hot {
  font-size: 12px;
  font-weight: 500;
  padding: 1px 8px;
  border-radius: 999px;
  background: var(--primary-soft);
  color: var(--primary);
}

.office-vendor {
  font-size: 13px;
  margin-top: 2px;
}

.office-slogan {
  margin: 0;
  font-size: 14px;
  line-height: 1.7;
  color: var(--portal-text-2);
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.office-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  min-height: 22px;
}

.office-foot {
  margin-top: auto;
  padding-top: 14px;
  border-top: 1px solid var(--portal-border);
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.office-foot .el-button + .el-button {
  margin-left: 0;
}

.detail-link {
  margin-left: auto !important;
}
</style>

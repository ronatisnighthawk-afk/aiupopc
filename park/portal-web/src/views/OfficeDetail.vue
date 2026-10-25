<template>
  <div class="container detail-page">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/office' }">{{ site.office.title }}</el-breadcrumb-item>
      <el-breadcrumb-item>{{ product?.name || '产品详情' }}</el-breadcrumb-item>
    </el-breadcrumb>

    <div v-loading="loading" class="office-detail">
      <template v-if="product">
        <div class="card detail-head">
          <div class="head-main">
            <div class="head-icon" :style="{ background: colorOf(product.vendor || product.name) }">
              {{ initialOf(product.name) }}
            </div>
            <div class="head-text">
              <h1>{{ product.name }}</h1>
              <div class="head-tags">
                <span class="tag tag--blue">{{ product.vendor }}</span>
                <span class="tag tag--gray">{{ labelOf(officeCategories, product.category) }}</span>
                <span v-for="tag in splitTags(product.tags)" :key="tag" class="mini-tag">{{ tag }}</span>
              </div>
              <p v-if="product.slogan" class="slogan">{{ product.slogan }}</p>
            </div>
          </div>
          <div class="head-actions">
            <el-button v-if="product.trialEnabled === 'Y'" type="primary" size="large" @click="openLead(product, '1')">
              申请试用
            </el-button>
            <el-button size="large" :type="product.trialEnabled === 'Y' ? 'default' : 'primary'" @click="openLead(product, '2')">
              采购咨询
            </el-button>
            <a v-if="product.linkable" :href="goUrl" target="_blank" rel="noopener" class="go-link">了解产品 ↗</a>
          </div>
        </div>

        <div class="detail-body">
          <div class="detail-main">
            <section v-if="product.description" class="card block">
              <h2>产品介绍</h2>
              <p class="text">{{ product.description }}</p>
            </section>
            <section v-if="lines(product.highlights).length" class="card block">
              <h2>核心能力</h2>
              <ul class="point-list">
                <li v-for="line in lines(product.highlights)" :key="line"><XaIcon name="check" />{{ line }}</li>
              </ul>
            </section>
            <section v-if="lines(product.scenarios).length" class="card block">
              <h2>典型场景</h2>
              <div class="scene-grid">
                <div v-for="line in lines(product.scenarios)" :key="line" class="scene">{{ line }}</div>
              </div>
            </section>
          </div>

          <aside class="detail-side">
            <div class="card block">
              <h3>适合谁用</h3>
              <p class="text">{{ product.audience || '各类团队与个人' }}</p>
              <h3>价格</h3>
              <p class="text">{{ product.priceNote || '以厂商官方报价为准' }}</p>
            </div>
            <div class="card block">
              <h3>我们能提供</h3>
              <ul class="service-list">
                <li>选型咨询：按团队规模和场景推荐方案</li>
                <li>试用开通：协助申请试用、开通企业版</li>
                <li>培训落地：上手培训与场景陪跑</li>
              </ul>
              <el-button type="primary" class="side-btn" @click="openLead(product, product.trialEnabled === 'Y' ? '1' : '2')">
                {{ product.trialEnabled === 'Y' ? '申请试用' : '采购咨询' }}
              </el-button>
            </div>
          </aside>
        </div>

        <p class="disclaimer muted">
          产品名称与商标归各自权利人所有。本平台提供选型咨询、试用开通协助与培训落地服务，产品功能与价格以厂商官方为准。
        </p>
      </template>
      <el-empty v-else-if="!loading" description="产品不存在或已下架">
        <router-link to="/office" class="more-link">返回{{ site.office.title }}</router-link>
      </el-empty>
    </div>

    <OfficeLeadDialog v-model="leadVisible" :product="leadTarget" :lead-type="leadType" />
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { getOfficeProduct, type OfficeProduct, officeCategories, officeGoUrl } from '@/api/office';
import OfficeLeadDialog from '@/components/OfficeLeadDialog.vue';
import XaIcon from '@/components/XaIcon.vue';
import { useOfficeLead } from '@/composables/useOfficeLead';
import { site } from '@/config/site';
import { labelOf, splitTags } from '@/constants/dicts';
import { colorOf, initialOf } from '@/utils/format';
import { currentRef } from '@/utils/promo';

const route = useRoute();
const loading = ref(true);
const product = ref<OfficeProduct | null>(null);
const { leadVisible, leadTarget, leadType, openLead } = useOfficeLead();

const lines = (text?: string) => (text || '').split('\n').map(line => line.trim()).filter(Boolean);
const goUrl = computed(() => (product.value ? officeGoUrl(product.value.productId, currentRef()) : '#'));

const load = async (id: string) => {
  loading.value = true;
  product.value = null;
  try {
    product.value = (await getOfficeProduct(id)).data;
    document.title = `${product.value.name} - ${site.office.title} - ${site.name}`;
  } catch {
    product.value = null;
  } finally {
    loading.value = false;
  }
};

watch(() => route.params.id as string, id => id && load(id), { immediate: true });
</script>

<style scoped>
.office-detail {
  min-height: 300px;
}

.detail-head {
  padding: 28px;
  display: flex;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
}

.head-main {
  display: flex;
  gap: 20px;
  min-width: 0;
  flex: 1 1 420px;
}

.head-icon {
  width: 72px;
  height: 72px;
  border-radius: 16px;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 30px;
  font-weight: 700;
}

.head-text {
  min-width: 0;
}

.head-text h1 {
  margin: 0 0 10px;
  font-size: 28px;
}

.head-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
}

.slogan {
  margin: 12px 0 0;
  color: var(--portal-text-2);
  line-height: 1.7;
}

.head-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.head-actions .el-button + .el-button {
  margin-left: 0;
}

.go-link {
  color: var(--primary);
  font-size: 14px;
  padding: 0 6px;
}

.go-link:hover {
  text-decoration: underline;
  text-underline-offset: 4px;
}

.detail-body {
  margin-top: 20px;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 20px;
  align-items: start;
}

.detail-main,
.detail-side {
  display: flex;
  flex-direction: column;
  gap: 20px;
  min-width: 0;
}

.block {
  padding: 24px;
}

.block h2 {
  margin: 0 0 14px;
  font-size: 20px;
}

.block h3 {
  margin: 0 0 8px;
  font-size: 16px;
}

.block h3:not(:first-child) {
  margin-top: 18px;
}

.text {
  margin: 0;
  line-height: 1.8;
  color: var(--portal-text-2);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.point-list,
.service-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.point-list li {
  display: flex;
  gap: 10px;
  line-height: 1.7;
}

.point-list li :deep(svg) {
  width: 18px;
  height: 18px;
  flex-shrink: 0;
  margin-top: 4px;
  color: var(--success);
}

.service-list li {
  font-size: 14px;
  color: var(--portal-text-2);
  line-height: 1.6;
}

.scene-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.scene {
  padding: 14px 16px;
  border-radius: 8px;
  background: var(--surface-subtle);
  line-height: 1.6;
}

.side-btn {
  width: 100%;
  margin-top: 18px;
}

.disclaimer {
  margin: 20px 0 0;
  font-size: 12px;
  line-height: 1.7;
}

@media (max-width: 900px) {
  .detail-body,
  .scene-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .detail-head {
    padding: 20px;
  }

  .head-main {
    flex-basis: 100%;
  }

  .head-icon {
    width: 56px;
    height: 56px;
    font-size: 24px;
  }
}
</style>

<template>
  <div>
    <PageHero :kicker="site.office.kicker" :title="site.office.title" :desc="site.office.desc" />

    <div class="container">
      <div class="service-strip">
        <div v-for="item in services" :key="item.title" class="service-item">
          <XaIcon :name="item.icon" />
          <div>
            <b>{{ item.title }}</b>
            <p>{{ item.desc }}</p>
          </div>
        </div>
      </div>

      <div class="filter-bar">
        <div class="filter-row">
          <span class="filter-label">分类</span>
          <span class="chip" :class="{ active: !category }" @click="category = ''">全部</span>
          <span
            v-for="item in usedCategories"
            :key="item.value"
            class="chip"
            :class="{ active: category === item.value }"
            @click="category = item.value"
          >
            {{ item.label }}
          </span>
          <el-input v-model="keyword" placeholder="搜索产品或厂商" clearable class="search-input" />
          <span class="muted result-count">共 {{ filtered.length }} 款产品</span>
        </div>
      </div>

      <div v-loading="loading" class="list-area">
        <div v-if="filtered.length" class="grid grid-3">
          <OfficeCard v-for="item in filtered" :key="item.productId" :product="item" @lead="openLead" />
        </div>
        <el-empty v-else-if="!loading" description="暂无符合条件的产品" />
      </div>

      <div class="card process">
        <h3>合作流程</h3>
        <div class="steps">
          <div v-for="(step, index) in steps" :key="step.title" class="step">
            <span class="step-no">{{ index + 1 }}</span>
            <div>
              <b>{{ step.title }}</b>
              <p>{{ step.desc }}</p>
            </div>
          </div>
        </div>
      </div>

      <p class="disclaimer muted">
        产品名称与商标归各自权利人所有。本平台提供选型咨询、试用开通协助与培训落地服务，产品功能与价格以厂商官方为准。
      </p>
    </div>

    <OfficeLeadDialog v-model="leadVisible" :product="leadTarget" :lead-type="leadType" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { listOfficeProducts, type OfficeProduct, officeCategories } from '@/api/office';
import OfficeCard from '@/components/OfficeCard.vue';
import OfficeLeadDialog from '@/components/OfficeLeadDialog.vue';
import PageHero from '@/components/PageHero.vue';
import XaIcon from '@/components/XaIcon.vue';
import { useOfficeLead } from '@/composables/useOfficeLead';
import { site } from '@/config/site';

const loading = ref(true);
const all = ref<OfficeProduct[]>([]);
const category = ref('');
const keyword = ref('');
const { leadVisible, leadTarget, leadType, openLead } = useOfficeLead();

const services = [
  { icon: 'help', title: '选型咨询', desc: '按团队规模和业务场景推荐合适的产品' },
  { icon: 'check', title: '试用开通', desc: '协助申请试用、开通企业版与账号配置' },
  { icon: 'users', title: '培训落地', desc: '上手培训与场景陪跑，让工具真正用起来' }
];

const steps = [
  { title: '提交咨询', desc: '登录后选择产品，提交试用申请或采购咨询' },
  { title: '顾问联系', desc: '1—2 个工作日内电话联系，了解需求、推荐方案' },
  { title: '试用与开通', desc: '协助开通试用或企业版，完成账号与权限配置' },
  { title: '培训落地', desc: '安排上手培训，进度可在个人中心查看' }
];

const usedCategories = computed(() => officeCategories.filter(item => all.value.some(p => p.category === item.value)));

const filtered = computed(() => {
  const kw = keyword.value.trim().toLowerCase();
  return all.value.filter(
    item =>
      (!category.value || item.category === category.value) &&
      (!kw || [item.name, item.vendor, item.tags, item.slogan].some(text => (text || '').toLowerCase().includes(kw)))
  );
});

onMounted(async () => {
  try {
    all.value = (await listOfficeProducts()).data || [];
  } finally {
    loading.value = false;
  }
});
</script>

<style scoped>
.service-strip {
  margin: 28px 0 8px;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.service-item {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  padding: 16px 18px;
  border: 1px solid var(--portal-border);
  border-radius: var(--portal-radius);
  background: var(--portal-card);
}

.service-item :deep(svg) {
  width: 22px;
  height: 22px;
  flex-shrink: 0;
  margin-top: 2px;
  color: var(--primary);
}

.service-item b {
  display: block;
  margin-bottom: 4px;
}

.service-item p {
  margin: 0;
  font-size: 13px;
  color: var(--portal-text-2);
  line-height: 1.6;
}

.filter-bar {
  margin-top: 20px;
}

.search-input {
  width: 220px;
  margin-left: auto;
}

.list-area {
  min-height: 200px;
  margin-top: 20px;
}

.process {
  margin-top: 32px;
  padding: 24px;
}

.process h3 {
  margin: 0 0 16px;
}

.steps {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.step {
  display: flex;
  gap: 12px;
}

.step-no {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  background: var(--primary-soft);
  color: var(--primary);
  font-weight: 700;
}

.step p {
  margin: 4px 0 0;
  font-size: 13px;
  color: var(--portal-text-2);
  line-height: 1.6;
}

.disclaimer {
  margin: 20px 0 48px;
  font-size: 12px;
  line-height: 1.7;
}

@media (max-width: 900px) {
  .steps {
    grid-template-columns: minmax(0, 1fr);
  }

  /* 手机上服务说明压成一行三格，只留图标和标题，让产品卡片尽量出现在第一屏 */
  .service-strip {
    margin-top: 20px;
    gap: 8px;
  }

  .service-item {
    flex-direction: column;
    align-items: center;
    gap: 6px;
    padding: 12px 6px;
    text-align: center;
  }

  .service-item b {
    margin-bottom: 0;
    font-size: 14px;
  }

  .service-item p {
    display: none;
  }

  .search-input {
    width: 100%;
    margin-left: 0;
  }
}
</style>

<template>
  <div>
    <PageHero
      kicker="一站受理 · 专业服务商承接 · 进度可查"
      title="服务大厅"
      desc="开办、财税、法务、知识产权、融资、空间、算力与人才，入驻 OPC 的非核心事务都可以在这里一键申请，由社区遴选的服务商承接。"
    >
      <div class="hero-actions">
        <el-button size="large" class="hero-btn" @click="router.push('/user?tab=coop')">查看我的服务申请</el-button>
      </div>
    </PageHero>

    <section class="section">
      <div class="container">
        <SectionTitle seal="服" title="服务目录" desc="选择需要的服务，提交后运营人员 1 个工作日内联系你" />
        <div class="grid grid-4">
          <div v-for="item in site.services" :key="item.value" class="card card--lift service-card">
            <span class="service-icon"><XaIcon :name="item.icon" /></span>
            <h3>{{ item.title }}</h3>
            <p>{{ item.desc }}</p>
            <el-button type="primary" plain @click="openApply(item.value)">申请服务</el-button>
          </div>
        </div>
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <SectionTitle seal="流" title="服务流程" desc="线上受理、线下办结，每一步都有记录" center />
        <ol class="flow">
          <li v-for="(step, index) in flow" :key="step.title">
            <span class="flow-no">{{ index + 1 }}</span>
            <b>{{ step.title }}</b>
            <p>{{ step.desc }}</p>
          </li>
        </ol>
      </div>
    </section>

    <section class="section">
      <div class="container provider">
        <div>
          <h2>服务机构入驻</h2>
          <p>
            代账、律所、知识产权代理、人力资源、投资机构等服务商，可以申请成为社区服务商：获得精准客源，服务过程与评价沉淀在平台上，
            也是园区考核服务成效的依据。
          </p>
        </div>
        <el-button type="primary" size="large" @click="router.push('/cooperation?type=8')">申请成为服务商</el-button>
      </div>
    </section>

    <ServiceApplyDialog
      v-model="applyVisible"
      :coop-type="current?.value || '9'"
      :title="`申请服务：${current?.title || ''}`"
      :tip="current ? `${current.title}：${current.desc}` : ''"
      placeholder="说明具体需求，例如主体类型、办理时间、预算或其他要求"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import PageHero from '@/components/PageHero.vue';
import SectionTitle from '@/components/SectionTitle.vue';
import ServiceApplyDialog from '@/components/ServiceApplyDialog.vue';
import XaIcon from '@/components/XaIcon.vue';
import { useLoginGate } from '@/composables/useLoginGate';
import { site } from '@/config/site';

const route = useRoute();
const router = useRouter();
const requireLogin = useLoginGate();
const applyVisible = ref(false);
const currentValue = ref('');
const current = computed(() => site.services.find(item => item.value === currentValue.value));

const flow = [
  { title: '在线申请', desc: '选择服务、说明需求' },
  { title: '派单对接', desc: '运营方分派服务商，1 个工作日内联系' },
  { title: '服务办理', desc: '服务商按约办理，进度可查' },
  { title: '办结评价', desc: '办结后评价，纳入服务商考核' }
];

const openApply = (value: string) => {
  if (!requireLogin('请先登录后再申请服务')) {
    return;
  }
  currentValue.value = value;
  applyVisible.value = true;
};

onMounted(() => {
  const apply = route.query.apply;
  if (typeof apply === 'string' && site.services.some(item => item.value === apply)) {
    openApply(apply);
  }
});
</script>

<style scoped>
.hero-actions {
  margin-top: 24px;
}

.hero-btn {
  border: none;
  font-weight: 600;
  color: var(--c-primary-deep);
  background: #fff;
}

.service-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 24px 22px;
}

.service-icon {
  width: 52px;
  height: 52px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  font-size: 26px;
  color: var(--c-primary-deep);
  background: #eaf1ff;
}

.service-card h3 {
  margin: 6px 0 0;
  font-size: 18px;
}

.service-card p {
  flex: 1;
  margin: 0;
  font-size: 14px;
  line-height: 1.7;
  color: var(--portal-text-2);
}

.service-card .el-button {
  align-self: flex-start;
}

.flow {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.flow li {
  position: relative;
  padding: 22px;
  border-radius: var(--portal-radius);
  background: var(--c-soft);
}

.flow-no {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  margin-bottom: 12px;
  border-radius: 50%;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, var(--c-primary-deep), var(--c-mint));
}

.flow b {
  font-size: 16px;
}

.flow p {
  margin: 6px 0 0;
  font-size: 14px;
  color: var(--portal-text-2);
}

.provider {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  padding: 32px 36px;
  border-radius: var(--portal-radius);
  background: linear-gradient(110deg, #eef4ff, #fff 70%);
  border: 1px solid var(--portal-border);
}

.provider h2 {
  margin: 0 0 10px;
  font-size: 22px;
}

.provider p {
  max-width: 760px;
  margin: 0;
  line-height: 1.8;
  color: var(--portal-text-2);
}

@media (max-width: 860px) {
  .flow {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .provider {
    flex-direction: column;
    align-items: flex-start;
    padding: 24px 20px;
  }
}
</style>

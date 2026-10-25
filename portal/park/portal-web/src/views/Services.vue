<template>
  <div>
    <PageHero
      kicker="把琐事交给社区，把时间留给手艺"
      title="服务大厅"
      desc="从开办公司到日常经营，按需要选择服务、提交申请，再到个人中心查看办理进度。"
    >
      <div class="hero-actions">
        <el-button size="large" class="hero-btn" @click="router.push('/user?tab=coop')">查看我的服务申请</el-button>
      </div>
    </PageHero>

    <section class="section">
      <div class="container">
        <SectionTitle seal="服" title="你需要哪一种支持？" desc="选择服务、说明需求，由社区协助对接。" />
        <div class="service-directory">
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
        <SectionTitle seal="流" title="从申请到办结，进度有处可查" desc="线上说明需求，按约对接办理。" />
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

.hero-btn { color: #fff; border: 1px solid var(--primary); background: var(--primary); font-weight: 500; }

.service-card {
  display: grid;
  grid-template-columns: 40px minmax(0, 1fr) auto;
  gap: 8px 20px;
  padding: 28px 0;
  border: 0;
  border-top: 1px solid var(--portal-border);
  background: transparent;
  border-radius: 0;
}

.service-directory { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 48px; }

.service-icon {
  width: 40px;
  height: 40px;
  display: grid;
  place-items: center;
  grid-row: 1 / 3;
  font-size: 27px;
  color: var(--brand-teal);
}

.service-card h3 {
  margin: 0;
  font-size: 17px;
  align-self: center;
}

.service-card p {
  grid-column: 2;
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--portal-text-2);
}

.service-card .el-button {
  grid-column: 3;
  grid-row: 1;
  align-self: center;
  padding-inline: 12px;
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
  padding: 20px 0;
  border-top: 1px solid var(--portal-border);
}

.flow-no {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  margin-bottom: 12px;
  border-radius: 6px;
  font-weight: 600;
  color: var(--brand-teal);
  background: var(--teal-soft);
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
  background: var(--teal-soft);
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
  .service-directory { grid-template-columns: minmax(0, 1fr); }
  .flow {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .provider {
    flex-direction: column;
    align-items: flex-start;
    padding: 24px 20px;
  }
}

@media (max-width: 640px) { .service-card { grid-template-columns: 32px minmax(0, 1fr); gap: 8px 12px; padding-block: 22px; } .service-icon { width: 32px; height: 32px; font-size: 24px; } .service-card .el-button { grid-column: 2; grid-row: 3; justify-self: start; margin-top: 4px; } .flow { gap: 12px; } .flow li { padding-top: 16px; } .flow p { font-size: 12px; } }
</style>

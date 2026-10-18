<template>
  <div class="home">
    <section class="hero">
      <div class="hero-bg" aria-hidden="true">
        <i class="orb orb-a"></i>
        <i class="orb orb-b"></i>
        <span class="hero-grid"></span>
      </div>
      <div class="container hero-inner">
        <div class="hero-text">
          <span class="hero-kicker"><i></i>面向园区与地方政府的 AI+OPC 社区综合服务平台</span>
          <h1>
            <span>让每个超级个体</span>
            <span class="hero-accent">长成一家公司</span>
          </h1>
          <p class="hero-slogan">{{ site.slogan }}</p>
          <p class="hero-desc">{{ site.description }}</p>
          <div class="hero-actions">
            <el-button type="primary" size="large" @click="router.push('/settle')">立即入驻</el-button>
            <el-button size="large" class="btn-outline" @click="router.push('/cooperation?type=8')">预约演示 / 社区共建</el-button>
            <a class="hero-link" href="#capabilities" @click.prevent="scrollTo('capabilities')">看平台能力 →</a>
          </div>
        </div>

        <div class="hero-panel">
          <div class="panel-head">
            <b>社区运行数据</b>
            <span class="live"><i></i>实时统计</span>
          </div>
          <div class="stat-grid">
            <div v-for="item in statItems" :key="item.label" class="stat">
              <b>{{ item.value }}</b>
              <span>{{ item.label }}</span>
            </div>
          </div>
          <div class="panel-flow">
            <span v-for="(step, index) in loop" :key="step">
              {{ step }}<i v-if="index < loop.length - 1">→</i>
            </span>
          </div>
        </div>
      </div>
    </section>

    <section id="capabilities" class="section section--white">
      <div class="container">
        <SectionTitle seal="01" title="一个平台，六大能力" desc="覆盖 OPC 社区从建设、招商到运营考核的全流程" center />
        <div class="grid grid-3">
          <router-link v-for="item in site.capabilities" :key="item.title" :to="item.to" class="card card--lift cap-card">
            <span class="cap-icon"><XaIcon :name="item.icon" /></span>
            <div>
              <h3>{{ item.title }}</h3>
              <p>{{ item.desc }}</p>
            </div>
          </router-link>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <SectionTitle seal="02" title="AI 能力中心" desc="Token、模型、算力、智能体一站供给，入驻 OPC 可用算力券、模型券抵扣" center />
        <div class="grid grid-4">
          <router-link v-for="item in markets" :key="item.title" :to="item.to" class="card card--lift market-col">
            <div class="market-head">
              <span class="market-icon"><XaIcon :name="item.icon" /></span>
              <div>
                <h3>{{ item.title }}</h3>
                <p>{{ item.desc }}</p>
              </div>
            </div>
            <ul>
              <li v-for="row in item.rows" :key="row.name">
                <span>{{ row.name }}</span>
                <em>{{ row.note }}</em>
              </li>
              <li v-if="!item.rows.length" class="muted">{{ item.empty }}</li>
            </ul>
            <span class="more-link">进入{{ item.title }} →</span>
          </router-link>
        </div>
        <div v-if="site.studioUrl" class="card studio-band">
          <span class="market-icon market-icon--accent"><XaIcon name="bulb" /></span>
          <div class="studio-text">
            <h3>AIGC 创作平台</h3>
            <p>文生视频、图生视频一键出片，商品短视频、品牌宣传片、漫剧素材都能做。</p>
          </div>
          <a :href="site.studioUrl" target="_blank" rel="noopener" class="el-button el-button--primary is-plain">打开创作平台 ↗</a>
        </div>
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <SectionTitle
          seal="03"
          title="供需大厅"
          desc="企业 AI 需求、内容创作、电商服务、货盘与产业场景在线发布，入驻 OPC 承接交付"
          more-to="/market"
          more-text="全部需求"
        />
        <div class="market-layout">
          <div>
            <div v-if="home.jobs.length" class="job-list">
              <JobCard v-for="item in home.jobs" :key="item.jobId" :job="item" />
            </div>
            <el-empty v-else-if="!loading" description="需求正在征集，敬请关注" />
          </div>
          <aside class="card demand-aside">
            <h3>有需求？交给社区里的超级个体</h3>
            <p>发布后由平台审核上架，定向推送给对口赛道的入驻 OPC，承接、交付、验收全程在线留痕。</p>
            <div class="type-chips">
              <router-link v-for="item in jobTypes" :key="item.value" :to="`/market?jobType=${item.value}`" class="chip">
                {{ item.label }}
              </router-link>
            </div>
            <el-button type="primary" @click="router.push('/market?publish=1')">发布需求</el-button>
          </aside>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <SectionTitle seal="04" title="服务大厅" desc="把开办、财税、法务、融资、空间、人才等非核心事务交给专业服务商" more-to="/services" more-text="进入服务大厅" />
        <div class="grid grid-4">
          <router-link
            v-for="item in site.services"
            :key="item.value"
            :to="`/services?apply=${item.value}`"
            class="card card--lift service-card"
          >
            <span class="service-icon"><XaIcon :name="item.icon" /></span>
            <h3>{{ item.title }}</h3>
            <p>{{ item.desc }}</p>
          </router-link>
        </div>
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <SectionTitle seal="05" title="政策 · 公告 · 活动" desc="扶持政策解读、平台通知与培训活动，第一时间送达" center />
        <div class="news-tabs">
          <span
            v-for="tab in newsTabs"
            :key="tab.value"
            class="chip"
            :class="{ active: newsTab === tab.value }"
            @click="newsTab = tab.value"
          >
            {{ tab.label }}
          </span>
        </div>
        <div class="card news-panel">
          <template v-if="currentNews.length">
            <router-link v-for="item in currentNews" :key="item.newsId" :to="`/news/${item.newsId}`" class="news-item">
              <span class="tag">{{ labelOf(newsCategories, item.category) || '资讯' }}</span>
              <span class="news-title">{{ item.title }}</span>
              <span class="muted news-date">{{ formatDate(item.publishTime) }}</span>
            </router-link>
          </template>
          <el-empty v-else :image-size="72" description="暂无内容" />
        </div>
        <div class="news-more">
          <router-link :to="currentTab.to" class="more-link">查看更多{{ currentTab.label }} →</router-link>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <SectionTitle seal="06" title="成果案例" desc="入驻 OPC 的真实交付与成长故事" more-to="/cases" more-text="全部案例" />
        <div v-if="cases.length" class="grid grid-3">
          <router-link v-for="item in cases" :key="item.newsId" :to="`/news/${item.newsId}`" class="card card--lift case-card">
            <span class="tag tag--gold">成果案例</span>
            <h3>{{ item.title }}</h3>
            <p>{{ item.summary }}</p>
            <span class="muted">{{ item.source || site.name }} · {{ formatDate(item.publishTime) }}</span>
          </router-link>
        </div>
        <el-empty v-else-if="!loading" description="案例整理中" />

        <div v-if="works.length" class="works-block">
          <div class="works-head">
            <h3>OPC 作品展厅</h3>
            <router-link to="/works" class="more-link">更多作品 →</router-link>
          </div>
          <div class="grid grid-4">
            <WorkCard v-for="item in works" :key="item.workId" :work="item" />
          </div>
        </div>
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <SectionTitle seal="07" title="入驻权益" desc="入驻即享政策、资源、订单与服务的组合支持" center />
        <div class="grid grid-3">
          <div v-for="item in site.benefits" :key="item.title" class="card benefit-card">
            <span class="benefit-icon"><XaIcon :name="item.icon" /></span>
            <div>
              <h3>{{ item.title }}</h3>
              <p>{{ item.desc }}</p>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="cta">
      <div class="container cta-inner">
        <div class="cta-text">
          <h2>四步入驻，拎包开工</h2>
          <ol class="cta-steps">
            <li v-for="step in site.settleSteps" :key="step.title">
              <b>{{ step.title }}</b>
              <span>{{ step.desc }}</span>
            </li>
          </ol>
          <p>园区运营方、服务机构和产业企业，也欢迎加入社区共建</p>
        </div>
        <div class="cta-actions">
          <el-button size="large" class="cta-primary" @click="router.push('/settle')">立即入驻</el-button>
          <el-button size="large" class="cta-ghost" @click="router.push('/cooperation?type=8')">预约演示</el-button>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import {
  getHome,
  getOpenStats,
  listNews,
  listWorks,
  type HomeData,
  type NewsItem,
  type PublicStats,
  type WorkItem
} from '@/api/portal';
import JobCard from '@/components/JobCard.vue';
import SectionTitle from '@/components/SectionTitle.vue';
import WorkCard from '@/components/WorkCard.vue';
import XaIcon from '@/components/XaIcon.vue';
import { site } from '@/config/site';
import { agentCategories, deployTypes, jobTypes, labelOf, modelTypes, newsCategories } from '@/constants/dicts';
import { formatDate } from '@/utils/format';

const router = useRouter();
const loading = ref(true);
const home = reactive<HomeData>({ models: [], agents: [], computes: [], news: [], jobs: [] });
const stats = ref<PublicStats | null>(null);
const cases = ref<NewsItem[]>([]);
const works = ref<WorkItem[]>([]);

/** 平台闭环：入驻—领券—用 AI—接订单—出成果 */
const loop = ['入驻', '领券', '用 AI', '接订单', '出成果'];

const statItems = computed(() => {
  const s = stats.value;
  const show = (value?: number) => (s ? (value ?? 0).toLocaleString() : '—');
  return [
    { label: '入驻 OPC', value: show(s?.settledCount) },
    { label: '注册会员', value: show(s?.memberCount) },
    { label: '在架需求', value: show(s?.demandCount) },
    { label: '承接报名', value: show(s?.matchCount) },
    { label: '服务申请', value: show(s?.serviceCount) },
    { label: '可用模型', value: show(s?.modelCount) }
  ];
});

const markets = computed(() => [
  {
    title: 'Token 超市',
    desc: '统一接口，按量计费',
    icon: 'developer',
    to: '/developer',
    rows: [
      { name: 'OpenAI 兼容接口', note: '一行代码接入' },
      { name: '令牌与用量账单', note: '实时可查' },
      { name: '模型券抵扣', note: '入驻 OPC 可领' }
    ],
    empty: ''
  },
  {
    title: '模型广场',
    desc: '主流模型一站选型',
    icon: 'model',
    to: '/models',
    rows: home.models.slice(0, 4).map(item => ({
      name: item.displayName || item.modelName,
      note: labelOf(modelTypes, item.modelType) || item.vendor
    })),
    empty: '模型持续上架中'
  },
  {
    title: '算力超市',
    desc: 'GPU 算力按需申领',
    icon: 'compute',
    to: '/compute',
    rows: home.computes.slice(0, 4).map(item => ({
      name: item.name,
      note: labelOf(deployTypes, item.deployType) || item.gpuModel
    })),
    empty: '算力资源持续上架中'
  },
  {
    title: '智能体广场',
    desc: '数字员工开箱即用',
    icon: 'agent',
    to: '/agents',
    rows: home.agents.slice(0, 4).map(item => ({
      name: item.name,
      note: labelOf(agentCategories, item.category)
    })),
    empty: '智能体持续上架中'
  }
]);

const newsTabs = [
  { value: '2', label: '政策解读', to: '/policy' },
  { value: '6', label: '通知公告', to: '/notices' },
  { value: '4', label: '活动培训', to: '/activities' }
];
const newsTab = ref('2');
const newsByCategory = reactive<Record<string, NewsItem[]>>({});
const currentNews = computed(() => newsByCategory[newsTab.value] || []);
const currentTab = computed(() => newsTabs.find(tab => tab.value === newsTab.value) || newsTabs[0]);

const scrollTo = (id: string) => document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' });

const loadNews = async (category: string) => {
  try {
    const res = await listNews({ category, pageNum: 1, pageSize: 6 });
    newsByCategory[category] = res.data.rows || [];
  } catch {
    newsByCategory[category] = [];
  }
};

onMounted(async () => {
  const tasks: Promise<unknown>[] = [
    getHome().then(res => Object.assign(home, res.data)),
    getOpenStats().then(res => (stats.value = res.data)),
    listNews({ category: '5', pageNum: 1, pageSize: 3 }).then(res => (cases.value = res.data.rows || [])),
    listWorks({ pageNum: 1, pageSize: 4 }).then(res => (works.value = res.data.rows || [])),
    ...newsTabs.map(tab => loadNews(tab.value))
  ];
  await Promise.allSettled(tasks);
  loading.value = false;
});
</script>

<style scoped>
.hero {
  position: relative;
  overflow: hidden;
  padding: 64px 0 72px;
  background: linear-gradient(180deg, #f7faff 0%, #eef4ff 100%);
}

.hero-bg {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(8px);
}

.orb-a {
  width: 520px;
  height: 520px;
  top: -220px;
  right: -120px;
  background: radial-gradient(circle, rgba(27, 79, 208, 0.16), transparent 68%);
}

.orb-b {
  width: 420px;
  height: 420px;
  bottom: -200px;
  left: -120px;
  background: radial-gradient(circle, rgba(16, 168, 143, 0.14), transparent 68%);
}

.hero-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(27, 79, 208, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(27, 79, 208, 0.06) 1px, transparent 1px);
  background-size: 44px 44px;
  mask-image: radial-gradient(ellipse 70% 80% at 70% 30%, #000 30%, transparent 75%);
}

.hero-inner {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  align-items: center;
  gap: 48px;
}

.hero-kicker {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 14px;
  border-radius: 999px;
  font-size: 13px;
  color: var(--c-primary-deep);
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(27, 79, 208, 0.2);
}

.hero-kicker i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--c-mint);
  box-shadow: 0 0 0 3px rgba(16, 168, 143, 0.18);
}

.hero h1 {
  margin: 22px 0 14px;
  font-family: var(--portal-display);
  font-size: 50px;
  line-height: 1.2;
  letter-spacing: 2px;
  color: var(--portal-text);
}

.hero h1 span {
  display: block;
}

.hero-accent {
  background: linear-gradient(90deg, var(--c-primary-deep), var(--c-mint));
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.hero-slogan {
  margin: 0 0 12px;
  font-size: 17px;
  font-weight: 600;
  letter-spacing: 1px;
  color: var(--c-primary-deep);
}

.hero-desc {
  max-width: 640px;
  margin: 0 0 30px;
  font-size: 15px;
  line-height: 1.9;
  color: var(--portal-text-2);
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
}

.btn-outline {
  color: var(--c-primary-deep);
  border-color: var(--c-primary-deep);
  background: transparent;
}

.btn-outline:hover,
.btn-outline:focus {
  color: #fff;
  border-color: var(--c-primary-deep);
  background: var(--c-primary-deep);
}

.hero-link {
  margin-left: 6px;
  font-weight: 600;
  color: var(--c-primary);
}

.hero-panel {
  padding: 22px 24px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid var(--portal-border);
  box-shadow: 0 24px 48px rgba(24, 48, 96, 0.1);
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.panel-head b {
  font-size: 16px;
}

.live {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--c-mint-deep);
}

.live i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--c-mint);
  animation: pulse 1.8s infinite;
}

@keyframes pulse {
  0% {
    box-shadow: 0 0 0 0 rgba(16, 168, 143, 0.5);
  }
  100% {
    box-shadow: 0 0 0 8px rgba(16, 168, 143, 0);
  }
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.stat {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px 12px;
  border-radius: 12px;
  background: linear-gradient(160deg, #f4f8ff, #fff);
  border: 1px solid #e3ebfa;
}

.stat b {
  font-family: var(--portal-display);
  font-size: 26px;
  color: var(--c-primary-deep);
}

.stat span {
  font-size: 12px;
  color: var(--portal-text-3);
}

.panel-flow {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 6px;
  margin-top: 16px;
  padding: 12px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(90deg, var(--c-primary-deep), var(--c-mint));
}

.panel-flow i {
  margin-left: 6px;
  font-style: normal;
  opacity: 0.7;
}

.cap-card {
  display: flex;
  gap: 16px;
  padding: 24px 22px;
}

.cap-icon,
.service-icon,
.benefit-icon {
  width: 48px;
  height: 48px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 14px;
  font-size: 24px;
  color: var(--c-primary-deep);
  background: #eaf1ff;
}

.cap-card h3,
.benefit-card h3 {
  margin: 2px 0 8px;
  font-size: 18px;
}

.cap-card p,
.benefit-card p {
  margin: 0;
  font-size: 14px;
  line-height: 1.75;
  color: var(--portal-text-2);
}

.market-col {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 22px 20px;
}

.market-head {
  display: flex;
  gap: 12px;
}

.market-icon {
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 12px;
  font-size: 22px;
  color: #fff;
  background: linear-gradient(135deg, var(--c-primary-deep), var(--c-mint));
}

.market-icon--accent {
  background: linear-gradient(135deg, var(--c-accent), #ffb547);
}

.market-head h3 {
  margin: 0 0 4px;
  font-size: 18px;
}

.market-head p {
  margin: 0;
  font-size: 13px;
  color: var(--portal-text-3);
}

.market-col ul {
  margin: 0;
  padding: 0;
  list-style: none;
}

.market-col li {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  padding: 9px 0;
  font-size: 14px;
  border-bottom: 1px dashed var(--portal-border);
}

.market-col li span {
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.market-col li em {
  flex-shrink: 0;
  font-style: normal;
  font-size: 12px;
  color: var(--portal-text-3);
}

.market-col .more-link {
  margin-top: auto;
}

.studio-band {
  display: flex;
  align-items: center;
  gap: 18px;
  margin-top: 20px;
  padding: 20px 24px;
  background: linear-gradient(110deg, #fff7f1, #fff 60%);
}

.studio-text {
  flex: 1;
}

.studio-text h3 {
  margin: 0 0 4px;
  font-size: 18px;
}

.studio-text p {
  margin: 0;
  font-size: 14px;
  color: var(--portal-text-2);
}

.studio-band .el-button {
  text-decoration: none;
}

.market-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 20px;
  align-items: start;
}

.job-list {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 12px;
}

.demand-aside {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 24px 22px;
  background: linear-gradient(160deg, #f2f7ff, #fff 70%);
}

.demand-aside h3 {
  margin: 0;
  font-size: 18px;
}

.demand-aside p {
  margin: 0;
  font-size: 14px;
  line-height: 1.75;
  color: var(--portal-text-2);
}

.type-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.service-card {
  padding: 22px 20px;
}

.service-card h3 {
  margin: 14px 0 6px;
  font-size: 17px;
}

.service-card p {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--portal-text-3);
}

.news-tabs {
  display: flex;
  justify-content: center;
  gap: 10px;
  margin: -8px 0 18px;
}

.news-panel {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 36px;
  min-height: 120px;
  padding: 8px 24px;
}

.news-panel:hover {
  box-shadow: none;
}

.news-panel .el-empty {
  grid-column: 1 / -1;
}

.news-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 16px 0;
  border-bottom: 1px solid var(--portal-border);
}

.news-item:hover .news-title {
  color: var(--el-color-primary);
}

.news-title {
  flex: 1;
  min-width: 0;
  font-size: 15px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.news-date {
  flex-shrink: 0;
  font-size: 13px;
}

.news-more {
  margin-top: 14px;
  text-align: center;
}

.case-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 22px;
}

.case-card .tag {
  align-self: flex-start;
}

.case-card h3 {
  margin: 0;
  font-size: 17px;
  line-height: 1.5;
}

.case-card p {
  flex: 1;
  margin: 0;
  font-size: 14px;
  line-height: 1.75;
  color: var(--portal-text-2);
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.case-card .muted {
  font-size: 13px;
}

.works-block {
  margin-top: 36px;
}

.works-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.works-head h3 {
  margin: 0;
  font-size: 20px;
}

.benefit-card {
  display: flex;
  gap: 16px;
  padding: 22px;
}

.benefit-icon {
  color: var(--c-mint-deep);
  background: #e6f7f3;
}

.cta {
  color: #fff;
  background:
    radial-gradient(600px 260px at 90% 0%, rgba(143, 227, 209, 0.25), transparent 60%),
    linear-gradient(118deg, var(--c-primary-dark), var(--c-primary-deep) 55%, var(--c-mint) 130%);
}

.cta-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  padding-top: 46px;
  padding-bottom: 46px;
}

.cta h2 {
  margin: 0 0 18px;
  font-family: var(--portal-display);
  font-size: 28px;
  letter-spacing: 2px;
}

.cta-steps {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 28px;
  margin: 0 0 14px;
  padding: 0;
  list-style: none;
  counter-reset: step;
}

.cta-steps li {
  display: flex;
  flex-direction: column;
  gap: 2px;
  counter-increment: step;
}

.cta-steps b::before {
  content: counter(step);
  display: inline-grid;
  place-items: center;
  width: 20px;
  height: 20px;
  margin-right: 6px;
  border-radius: 50%;
  font-size: 12px;
  color: var(--c-primary-deep);
  background: #8fe3d1;
}

.cta-steps span {
  padding-left: 26px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.78);
}

.cta p {
  margin: 0;
  font-size: 13px;
  color: #d4e6ff;
}

.cta-actions {
  display: flex;
  gap: 12px;
  flex-shrink: 0;
}

.cta-primary {
  color: var(--c-primary-deep);
  background: #fff;
  border-color: #fff;
  font-weight: 600;
}

.cta-primary:hover,
.cta-primary:focus {
  color: var(--c-primary-deep);
  background: #eef4ff;
  border-color: #eef4ff;
}

.cta-ghost {
  color: #fff;
  background: transparent;
  border-color: rgba(255, 255, 255, 0.6);
}

.cta-ghost:hover,
.cta-ghost:focus {
  color: #fff;
  background: rgba(255, 255, 255, 0.12);
  border-color: #fff;
}

@media (max-width: 1024px) {
  .hero-inner {
    grid-template-columns: minmax(0, 1fr);
  }

  .hero-panel {
    max-width: 560px;
  }

  .market-layout {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 860px) {
  .news-panel {
    grid-template-columns: minmax(0, 1fr);
  }

  .cta-inner {
    flex-direction: column;
    align-items: flex-start;
  }

  .studio-band {
    flex-direction: column;
    align-items: flex-start;
  }
}

@media (max-width: 640px) {
  .hero {
    padding: 40px 0 48px;
  }

  .hero h1 {
    font-size: 32px;
    letter-spacing: 1px;
  }

  .hero-slogan {
    font-size: 15px;
  }

  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .grid-4,
  .grid-3 {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>

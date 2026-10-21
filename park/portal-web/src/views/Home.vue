<template>
  <div class="home">
    <section class="hero">
      <div class="container hero-inner">
        <div class="hero-text">
          <p class="hero-kicker"><i></i>AIupOPC 园区社区 · 从这里开始你的下一单</p>
          <h1>有手艺，<br />就有<span class="hero-accent">下一步。</span></h1>
          <p class="hero-lead">找产业需求，用 AI 开工。</p>
          <p class="hero-desc">让你的技能连接产业需求。<br />从一个项目开始，社区陪你把生意做下去。</p>
          <div class="hero-actions">
            <router-link to="/market" class="action-button action-button--primary">找产业需求<XaIcon name="arrow" /></router-link>
            <router-link to="/market?publish=1" class="action-button action-button--outline">发布需求<XaIcon name="arrow" /></router-link>
          </div>
          <div class="hero-support"><router-link to="/settle">申请入驻，了解社区支持 ↗</router-link><router-link to="/user">我的申请与进度 →</router-link></div>
        </div>

        <div class="hero-side">
          <figure class="hero-visual">
            <img src="/park-creator-scene.webp" width="1536" height="1024" alt="创业者围绕产品原型讨论设计的概念场景" fetchpriority="high" />
            <figcaption><span>创作场景示意 · 非真实用户案例</span><span>AI 生成</span></figcaption>
          </figure>
          <div class="related-demand" aria-labelledby="related-demand-title">
            <div class="related-label"><span id="related-demand-title">让创造力，遇见一个产业需求</span><span v-if="site.demoNotice" class="sample-label">示例数据</span></div>
            <div v-if="home.jobs.length">
              <router-link v-for="item in home.jobs.slice(0, 1)" :key="item.jobId" :to="`/market/${item.jobId}`" class="related-job">
                <span class="related-copy"><span class="related-meta"><span>{{ labelOf(jobTypes, item.jobType) || '需求' }}</span><span v-if="item.company">{{ item.company }}</span><span v-if="item.auditStatus && taskAuditStatuses[item.auditStatus]">{{ taskAuditStatuses[item.auditStatus].label }}</span></span><b>{{ item.title }}</b></span>
                <span class="related-budget">{{ item.salary || '面议' }}</span><XaIcon name="arrow" />
              </router-link>
            </div>
            <div v-else-if="homeLoadFailed" class="related-feedback"><span>社区需求暂时没有加载出来</span><router-link to="/market">进入供需大厅 →</router-link></div>
            <p v-else-if="loading" class="related-feedback" role="status">正在加载社区需求…</p>
            <div v-else class="related-feedback"><span>需求正在征集</span><router-link to="/market">浏览或发布需求 →</router-link></div>
          </div>
        </div>
      </div>
      <nav class="container task-strip" aria-label="常用任务">
        <router-link to="/market"><span class="task-icon"><XaIcon name="job" /></span><span><b>找项目</b><small>按方向浏览产业需求</small></span><span class="task-arrow">↗</span></router-link>
        <router-link to="/developer"><span class="task-icon"><XaIcon name="model" /></span><span><b>用 AI</b><small>模型、算力与创作工具</small></span><span class="task-arrow">↗</span></router-link>
        <router-link to="/services"><span class="task-icon"><XaIcon name="building" /></span><span><b>办服务</b><small>工商、财税、法务与空间</small></span><span class="task-arrow">↗</span></router-link>
        <router-link to="/policy"><span class="task-icon"><XaIcon name="policy" /></span><span><b>看政策</b><small>扶持政策与申报信息</small></span><span class="task-arrow">↗</span></router-link>
      </nav>
    </section>

    <section id="demands" class="section demand-section">
      <div class="container">
        <SectionTitle seal="01" title="把你的能力，放进产业需求里" desc="找到适合的项目，再带上方案和作品去沟通。" more-to="/market" more-text="浏览供需大厅" />
        <div class="market-layout">
          <div>
            <div class="type-links" aria-label="按需求类型浏览"><router-link v-for="item in jobTypes" :key="item.value" :to="`/market?jobType=${item.value}`">{{ item.label }}<span>↗</span></router-link></div>
            <div v-if="homeLoadFailed" class="demand-feedback"><h3>需求暂时没有加载出来</h3><p>这不代表社区没有需求。请稍后再试，或进入供需大厅查看。</p><router-link to="/market" class="more-link">进入供需大厅 →</router-link></div>
            <div v-else-if="home.jobs.length" class="job-list"><JobCard v-for="item in home.jobs" :key="item.jobId" :job="item" /></div>
            <el-empty v-else-if="!loading" description="需求正在征集，敬请关注" />
          </div>
          <aside class="demand-aside">
            <span class="aside-kicker">让需求遇见合适的人</span><h3>你出题，<br />社区一起想办法。</h3><p>写下项目目标、交付要求和预算。需求经审核后上架，供入驻 OPC 浏览与报名。</p>
            <router-link to="/market?publish=1" class="action-button action-button--primary">发布需求<XaIcon name="arrow" /></router-link>
            <router-link to="/user?tab=task" class="quiet-link">管理我发布的需求 →</router-link>
          </aside>
        </div>
      </div>
    </section>

    <section class="section services-section">
      <div class="container services-layout">
        <div class="services-intro"><span class="section-kicker">02 / 服务大厅</span><h2>专注你的手艺，<br />琐事交给社区。</h2><p>从开办公司到日常经营，<br />找到需要的服务，再按进度办理。</p><router-link to="/services" class="more-link">查看全部服务 →</router-link><router-link to="/user?tab=coop" class="quiet-link">我的服务申请 ↗</router-link></div>
        <div class="services-directory"><router-link v-for="item in site.services" :key="item.value" :to="`/services?apply=${item.value}`" class="service-item"><span class="service-icon"><XaIcon :name="item.icon" /></span><span><b>{{ item.title }}</b><small>{{ item.desc }}</small></span><span class="service-arrow">↗</span></router-link></div>
      </div>
    </section>

    <section id="ai-resources" class="section ai-section">
      <div class="container">
        <SectionTitle seal="03" title="好工具，让想法更快落地" desc="选模型、接 API、找算力，也可以直接打开创作台。" />
        <div class="resource-grid"><router-link v-for="item in markets" :key="item.title" :to="item.to" class="resource-col"><div class="resource-head"><XaIcon :name="item.icon" /><h3>{{ item.title }}</h3></div><p>{{ item.desc }}</p><ul><li v-for="row in item.rows.slice(0, 3)" :key="row.name"><span>{{ row.name }}</span><em>{{ row.note }}</em></li><li v-if="!item.rows.length" class="muted">{{ item.empty }}</li></ul><span class="more-link">进入{{ item.title }} →</span></router-link></div>
        <div v-if="site.studioUrl" class="studio-band"><div class="studio-symbol"><XaIcon name="bulb" /></div><div class="studio-text"><span>把想法变成画面</span><h3>AIGC 创作台</h3><p>文生视频、图生视频与分镜创作，用社区账号登录。</p></div><a :href="site.studioUrl" target="_blank" rel="noopener" class="action-button action-button--outline">打开创作台 ↗</a></div>
        <div class="eco-row"><span>生态合作伙伴</span><img src="/partners/v2/partner-alibaba.png" alt="Alibaba" /><img src="/partners/v2/partner-qingcheng.png" alt="阿里巴巴青橙计划" /><img src="/partners/v2/partner-tmall-campus.png" alt="天猫校园" /><img src="/partners/v2/partner-qwen-office.png" alt="千问办公" /><p>接入阿里云 AI 资源（含千问办公）；校园社区为阿里巴巴·青橙计划「天猫校园 OPC 创业实践基地」合作伙伴。</p></div>
      </div>
    </section>

    <section class="section news-section">
      <div class="container news-layout">
        <div class="news-intro"><span class="section-kicker">04 / 社区信息</span><h2>留意身边的<br />新机会。</h2><p>政策解读、社区通知与活动培训，按你关心的方向查看。</p><router-link :to="currentTab.to" class="more-link">更多{{ currentTab.label }} →</router-link></div>
        <div class="news-content"><div class="news-tabs"><button v-for="tab in newsTabs" :key="tab.value" class="chip" type="button" :aria-pressed="newsTab === tab.value" :class="{ active: newsTab === tab.value }" @click="newsTab = tab.value">{{ tab.label }}</button></div><div class="news-list"><template v-if="currentNews.length"><router-link v-for="item in currentNews" :key="item.newsId" :to="`/news/${item.newsId}`" class="news-item"><span class="tag">{{ labelOf(newsCategories, item.category) || '资讯' }}</span><span class="news-title">{{ item.title }}</span><span class="muted news-date">{{ formatDate(item.publishTime) }}</span><span class="news-arrow">↗</span></router-link></template><el-empty v-else :image-size="72" description="暂无内容" /></div></div>
      </div>
    </section>

    <section class="section cases-section">
      <div class="container">
        <SectionTitle seal="05" title="从一件作品，认识一种可能" :desc="site.demoNotice ? '以下案例为示例数据，用于了解平台的内容组织；不代表实际交付成果。' : '浏览社区发布的案例与作品，了解不同的创作方向。'" more-to="/cases" more-text="查看社区案例" />
        <div v-if="cases.length" class="case-grid"><router-link v-for="item in cases" :key="item.newsId" :to="`/news/${item.newsId}`" class="case-item"><span class="case-label">{{ site.demoNotice ? '案例示例' : '社区案例' }}</span><h3>{{ item.title }}</h3><p>{{ item.summary }}</p><div><span>{{ item.source || site.name }} · {{ formatDate(item.publishTime) }}</span><span>↗</span></div></router-link></div><el-empty v-else-if="!loading" description="案例整理中" />
        <div class="works-block"><div class="works-head"><h3>社区作品展厅</h3><router-link to="/works" class="more-link">查看作品 →</router-link></div><div v-if="works.length" class="grid grid-4"><WorkCard v-for="item in works" :key="item.workId" :work="item" /></div><p v-else-if="!loading" class="works-empty">用作品记录你的能力。<router-link to="/portfolio">管理我的作品集 →</router-link></p></div>
      </div>
    </section>

    <section id="capabilities" class="section community-section">
      <div class="container">
        <SectionTitle seal="06" title="一个社区，支撑每一步" desc="入驻、资源、订单与经营服务，都能从这里找到入口。" more-to="/about" more-text="了解平台" />
        <div class="cap-grid"><router-link v-for="item in site.capabilities" :key="item.title" :to="item.to" class="cap-item"><XaIcon :name="item.icon" /><span><b>{{ item.title }}</b><small>{{ item.desc }}</small></span><span class="cap-arrow">↗</span></router-link></div>
        <details class="community-details"><summary>入驻后，可以获得哪些支持？<span>查看入驻权益</span></summary><div class="benefit-grid"><div v-for="item in site.benefits" :key="item.title" class="benefit-item"><XaIcon :name="item.icon" /><div><h3>{{ site.demoNotice && item.title === '真实订单对接' ? '产业需求对接' : item.title }}</h3><p>{{ item.desc }}</p></div></div></div><router-link to="/settle" class="more-link">了解入驻与申请 →</router-link></details>
        <details class="community-details community-overview"><summary>社区运行数据<span>{{ site.demoNotice ? '演示环境统计，非实际运营成效' : '查看入驻、需求和资源概览' }}</span></summary><p class="stats-note">{{ site.demoNotice ? '以下为当前演示环境接口返回的数据，不作为真实运营成果。' : '以下数据来自平台公开统计接口；未取得的数据以「—」展示。' }}</p><div class="stat-grid"><div v-for="item in statItems" :key="item.label" class="stat"><span>{{ item.label }}</span><b>{{ item.value }}</b></div></div></details>
      </div>
    </section>

    <section class="cta"><div class="container cta-inner"><div class="cta-text"><span>从这里，把下一步走出来。</span><h2>一门手艺，<br />也能成为一门生意。</h2><ol class="cta-steps"><li v-for="step in site.settleSteps" :key="step.title"><b>{{ step.title }}</b><span>{{ step.desc }}</span></li></ol></div><div class="cta-actions"><router-link to="/settle" class="action-button action-button--light">申请入驻<XaIcon name="arrow" /></router-link><p>园区运营方、服务机构和产业企业<br />也可以加入社区共建。</p><router-link to="/cooperation?type=8" class="cta-cooperate">预约演示 / 社区共建 ↗</router-link></div></div></section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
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
import { agentCategories, deployTypes, jobTypes, labelOf, modelTypes, newsCategories, taskAuditStatuses } from '@/constants/dicts';
import { formatDate } from '@/utils/format';

const loading = ref(true);
const homeLoadFailed = ref(false);
const home = reactive<HomeData>({ models: [], agents: [], computes: [], news: [], jobs: [] });
const stats = ref<PublicStats | null>(null);
const cases = ref<NewsItem[]>([]);
const works = ref<WorkItem[]>([]);
const statItems = computed(() => {
  const s = stats.value;
  const show = (value?: number) => (typeof value === 'number' ? value.toLocaleString() : '—');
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
    getHome().then(res => Object.assign(home, res.data)).catch(() => { homeLoadFailed.value = true; }),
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
.hero { padding: 40px 0 0; background: var(--portal-bg); }
.hero-inner { display: grid; grid-template-columns: minmax(0, .95fr) minmax(0, 1.05fr); align-items: center; gap: 64px; }
.hero-text { min-width: 0; padding: 12px 0; }
.hero-kicker { display: flex; align-items: center; gap: 8px; margin: 0; font-size: 12px; color: var(--portal-text-2); }
.hero-kicker i { width: 6px; height: 6px; border-radius: 50%; background: var(--brand-coral); }
.hero h1 { margin: 20px 0; font-size: clamp(42px, 4.2vw, 60px); line-height: 1.2; letter-spacing: -2px; }
.hero-accent { position: relative; color: var(--primary); display: inline-block; }
.hero-accent::after { content: ''; position: absolute; width: 60%; height: 3px; left: 0; bottom: -5px; background: var(--brand-coral); transform: rotate(-2deg); }
.hero-lead { margin: 24px 0 8px; font-size: 20px; color: var(--portal-text); font-weight: 500; }
.hero-desc { margin: 0; color: var(--portal-text-2); font-size: 15px; line-height: 1.9; }
.hero-actions { display: flex; flex-wrap: wrap; gap: 12px; margin-top: 28px; }
.hero-support { display: flex; flex-wrap: wrap; gap: 8px 24px; margin-top: 20px; font-size: 12px; color: var(--portal-text-2); }
.hero-support a:hover { color: var(--primary); text-decoration: underline; text-underline-offset: 4px; }
.action-button { display: inline-flex; justify-content: center; align-items: center; gap: 24px; min-height: 46px; padding: 10px 20px; border: 1px solid transparent; border-radius: 6px; font-size: 14px; font-weight: 500; }
.action-button .xa-icon { width: 18px; height: 18px; }
.action-button--primary { background: var(--primary); color: #fff; }
.action-button--primary:hover { background: var(--primary-hover); }
.action-button--outline { border-color: #9aa6a4; color: var(--portal-text); background: transparent; }
.action-button--outline:hover { background: #eef2ee; color: var(--primary); border-color: var(--primary); }
.hero-side { min-width: 0; }
.hero-visual { margin: 0; }
.hero-visual > img { display: block; width: 100%; height: auto; object-fit: contain; object-position: center; border-radius: 10px 10px 40px 10px; background: #eeeee6; }
.hero-visual figcaption { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-top: 9px; font-size: 10px; line-height: 1.5; color: var(--portal-text-3); }
.related-demand { margin-top: 18px; border-top: 1px solid var(--portal-border); padding-top: 12px; }
.related-label { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 8px; color: var(--brand-teal); font-size: 11px; }
.sample-label { padding: 2px 7px; color: #85503f; background: #fcebe3; border-radius: 3px; font-size: 10px; white-space: nowrap; }
.related-job { display: flex; align-items: center; gap: 16px; padding-top: 10px; }
.related-copy { display: flex; flex: 1; flex-direction: column; min-width: 0; gap: 5px; }
.related-meta { display: flex; align-items: center; flex-wrap: wrap; gap: 4px 12px; color: var(--portal-text-3); font-size: 10px; }
.related-copy > b { display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; margin: 0; font-size: 14px; line-height: 1.55; font-weight: 500; overflow-wrap: anywhere; }
.related-budget { flex-shrink: 0; font-size: 14px; font-weight: 600; color: var(--primary); font-variant-numeric: tabular-nums; }
.related-job > .xa-icon { flex-shrink: 0; width: 17px; height: 17px; color: var(--brand-teal); }
.related-job:hover .related-copy > b { color: var(--primary); text-decoration: underline; text-underline-offset: 4px; }
.related-feedback { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 8px 16px; min-height: 54px; margin: 0; padding-top: 8px; font-size: 12px; color: var(--portal-text-3); }
.related-feedback > a { color: var(--primary); text-decoration: underline; text-underline-offset: 4px; }
.demand-feedback { padding: 28px 24px; border: 1px solid var(--portal-border); border-radius: 8px; background: var(--surface); }
.demand-feedback h3 { margin: 0 0 8px; font-size: 18px; }
.demand-feedback p { margin: 0 0 18px; color: var(--portal-text-2); font-size: 13px; line-height: 1.8; }
.task-strip { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); margin-top: 36px; }
.task-strip > a { display: flex; align-items: center; gap: 14px; padding: 22px 20px; border-top: 1px solid var(--portal-border); border-bottom: 1px solid var(--portal-border); }
.task-strip > a:first-child { padding-left: 0; }
.task-strip > a:last-child { padding-right: 0; }
.task-strip > a + a { border-left: 1px solid var(--portal-border); }
.task-icon { display: flex; font-size: 24px; color: var(--brand-teal); }
.task-strip b { display: block; font-size: 15px; font-weight: 600; }
.task-strip small { display: block; margin-top: 3px; color: var(--portal-text-3); font-size: 11px; }
.task-arrow { margin-left: auto; color: var(--portal-text-3); }
.task-strip > a:hover b { color: var(--primary); }
.market-layout { display: grid; grid-template-columns: minmax(0, 1fr) 276px; gap: 28px; align-items: start; }
.type-links { display: flex; flex-wrap: wrap; gap: 8px 20px; margin: 0 0 20px; }
.type-links a { display: inline-flex; align-items: center; gap: 6px; color: var(--portal-text-2); font-size: 12px; }
.type-links a:hover { color: var(--primary); text-decoration: underline; text-underline-offset: 3px; }
.type-links span { color: var(--brand-teal); font-size: 11px; }
.job-list { display: grid; gap: 12px; }
.demand-aside { display: flex; flex-direction: column; gap: 18px; padding: 24px; background: var(--teal-soft); border-radius: 8px; }
.aside-kicker { font-size: 11px; color: var(--brand-teal); }
.demand-aside h3 { margin: 0; font-size: 27px; line-height: 1.45; letter-spacing: -.5px; }
.demand-aside p { margin: 0; font-size: 13px; color: var(--portal-text-2); line-height: 1.8; }
.quiet-link { display: inline-block; font-size: 12px; color: var(--portal-text-2); }
.quiet-link:hover { color: var(--primary); text-decoration: underline; text-underline-offset: 3px; }
.services-section { background: #f0f2eb; }
.services-layout { display: grid; grid-template-columns: 300px minmax(0, 1fr); gap: 60px; }
.section-kicker { color: var(--brand-teal); font-size: 11px; letter-spacing: .6px; }
.services-intro h2, .news-intro h2 { margin: 16px 0; font-size: 32px; line-height: 1.4; letter-spacing: -.7px; }
.services-intro p, .news-intro p { margin: 0 0 24px; font-size: 14px; line-height: 1.9; color: var(--portal-text-2); }
.services-intro .quiet-link { display: block; margin-top: 14px; }
.services-directory { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 32px; }
.service-item { display: flex; align-items: flex-start; gap: 14px; padding: 20px 0; border-top: 1px solid #d4dbd3; }
.service-icon { display: flex; color: var(--brand-teal); font-size: 23px; padding-top: 2px; flex-shrink: 0; }
.service-item > span:nth-child(2) { flex: 1; min-width: 0; }
.service-item b { display: block; font-size: 15px; font-weight: 500; }
.service-item small { display: block; margin-top: 5px; font-size: 12px; color: var(--portal-text-2); line-height: 1.7; }
.service-arrow { color: var(--portal-text-3); font-size: 12px; }
.service-item:hover b { color: var(--primary); text-decoration: underline; text-underline-offset: 4px; }
.resource-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); border-top: 1px solid var(--portal-border); border-bottom: 1px solid var(--portal-border); }
.resource-col { display: flex; flex-direction: column; padding: 24px 24px 24px 0; min-width: 0; }
.resource-col + .resource-col { padding-left: 24px; border-left: 1px solid var(--portal-border); }
.resource-head { display: flex; align-items: center; gap: 10px; }
.resource-head > .xa-icon { font-size: 22px; color: var(--brand-teal); }
.resource-head h3 { margin: 0; font-size: 17px; }
.resource-col > p { margin: 8px 0 18px; color: var(--portal-text-3); font-size: 12px; }
.resource-col ul { flex: 1; margin: 0 0 20px; padding: 0; list-style: none; }
.resource-col li { display: flex; align-items: baseline; justify-content: space-between; gap: 8px; padding: 8px 0; font-size: 12px; }
.resource-col li span { min-width: 0; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
.resource-col li em { font-style: normal; color: var(--portal-text-3); font-size: 10px; white-space: nowrap; }
.resource-col .more-link { font-size: 12px; }
.studio-band { display: flex; align-items: center; gap: 20px; padding: 26px 32px; margin-top: 28px; background: #e8edf3; border-radius: 8px; }
.studio-symbol { font-size: 34px; color: var(--primary); }
.studio-text { flex: 1; min-width: 0; }
.studio-text > span { display: block; font-size: 11px; color: var(--primary); }
.studio-text h3 { margin: 4px 0; font-size: 22px; }
.studio-text p { margin: 0; font-size: 13px; color: var(--portal-text-2); }
.news-section { border-block: 1px solid var(--portal-border); }
.news-layout { display: grid; grid-template-columns: 300px minmax(0, 1fr); gap: 60px; }
.news-tabs { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 16px; }
.news-item { display: flex; align-items: center; gap: 12px; padding: 18px 0; border-top: 1px solid var(--portal-border); }
.news-title { flex: 1; min-width: 0; font-size: 14px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.news-date { font-size: 11px; font-variant-numeric: tabular-nums; white-space: nowrap; }
.news-arrow { font-size: 12px; color: var(--brand-teal); }
.news-item:hover .news-title { color: var(--primary); }
.case-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 28px; }
.case-item { padding: 24px 0; border-top: 2px solid #9db8c4; }
.case-item:nth-child(2) { border-top-color: #b5b7a6; }
.case-item:nth-child(3) { border-top-color: #dca78d; }
.case-label { font-size: 11px; color: var(--brand-teal); }
.case-item h3 { margin: 12px 0; font-size: 19px; line-height: 1.6; }
.case-item p { margin: 0 0 18px; font-size: 13px; color: var(--portal-text-2); display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; line-height: 1.8; }
.case-item > div { display: flex; justify-content: space-between; gap: 8px; font-size: 11px; color: var(--portal-text-3); }
.case-item:hover h3 { color: var(--primary); }
.works-block { margin-top: 36px; }
.works-head { display: flex; align-items: center; justify-content: space-between; gap: 20px; margin-bottom: 20px; }
.works-head h3 { margin: 0; font-size: 20px; }
.works-empty { padding: 24px 0; font-size: 13px; color: var(--portal-text-2); }
.works-empty a { color: var(--primary); margin-left: 12px; }
.community-section { background: #f0f2eb; }
.cap-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 0 32px; }
.cap-item { display: flex; align-items: flex-start; gap: 12px; padding: 22px 0; border-top: 1px solid #d4dbd3; }
.cap-item > .xa-icon { flex-shrink: 0; color: var(--brand-teal); font-size: 22px; margin-top: 1px; }
.cap-item > span:nth-child(2) { flex: 1; min-width: 0; }
.cap-item b { display: block; font-size: 15px; }
.cap-item small { display: block; margin-top: 7px; color: var(--portal-text-2); font-size: 12px; line-height: 1.8; }
.cap-arrow { color: var(--portal-text-3); font-size: 11px; }
.cap-item:hover b { color: var(--primary); }
.community-details { margin-top: 28px; border-block: 1px solid #d4dbd3; padding-bottom: 0; }
.community-details + .community-details { margin-top: -1px; }
.community-details summary { cursor: pointer; padding: 18px 0; color: var(--portal-text); font-size: 14px; }
.community-details summary span { margin-left: 16px; color: var(--portal-text-3); font-size: 11px; }
.community-details[open] { padding-bottom: 24px; }
.benefit-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 24px; padding: 8px 0 24px; }
.benefit-item { display: flex; align-items: flex-start; gap: 12px; }
.benefit-item > .xa-icon { color: var(--brand-teal); font-size: 21px; flex-shrink: 0; margin-top: 3px; }
.benefit-item h3 { margin: 0 0 6px; font-size: 14px; }
.benefit-item p { margin: 0; font-size: 12px; line-height: 1.8; color: var(--portal-text-2); }
.stats-note { margin: 0 0 16px; font-size: 12px; color: var(--portal-text-3); }
.stat-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; }
.stat { display: flex; align-items: center; justify-content: space-between; padding: 16px; border-top: 1px solid #d4dbd3; }
.stat span { font-size: 12px; color: var(--portal-text-2); }
.stat b { font-size: 24px; font-variant-numeric: tabular-nums; }
.cta { color: #fff; background: var(--nav-bg); }
.cta-inner { display: flex; align-items: center; justify-content: space-between; gap: 40px; padding-block: 48px; }
.cta-text > span { font-size: 12px; color: #adc2cb; }
.cta-text h2 { margin: 16px 0 24px; font-size: 36px; line-height: 1.3; letter-spacing: -.6px; }
.cta-steps { display: flex; flex-wrap: wrap; gap: 16px 24px; padding: 0; margin: 0; list-style: none; }
.cta-steps li { display: flex; flex-direction: column; gap: 4px; }
.cta-steps b { font-size: 13px; }
.cta-steps span { font-size: 11px; color: #adc2cb; }
.cta-actions { display: flex; flex-direction: column; align-items: flex-start; gap: 20px; }
.action-button--light { color: var(--primary); background: #fff; }
.action-button--light:hover { background: #edf3fc; }
.cta-actions p { margin: 0; color: #adc2cb; font-size: 12px; line-height: 1.8; }
.cta-cooperate { font-size: 13px; color: #fff; border-bottom: 1px solid #8a9eac; padding-bottom: 5px; }
@media (max-width: 1100px) { .hero-inner { gap: 32px; } .hero h1 { font-size: 45px; } .services-layout, .news-layout { grid-template-columns: 240px minmax(0, 1fr); gap: 32px; } .resource-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } .resource-col { border-bottom: 1px solid var(--portal-border); } .resource-col:nth-child(3) { padding-left: 0; border-left: 0; } .resource-col:nth-child(3), .resource-col:nth-child(4) { border-bottom: 0; } .market-layout { grid-template-columns: minmax(0, 1fr) 240px; } }
@media (max-width: 860px) { .hero-inner { grid-template-columns: minmax(0, 1fr); gap: 28px; align-items: start; } .hero { padding-top: 32px; } .hero-text { padding: 0; } .hero h1 { font-size: 46px; } .task-strip { grid-template-columns: repeat(2, minmax(0, 1fr)); margin-top: 28px; } .task-strip > a { border-bottom: 0; padding: 18px 16px; } .task-strip > a:nth-child(3) { border-left: 0; padding-left: 0; } .task-strip > a:nth-child(3), .task-strip > a:nth-child(4) { border-bottom: 1px solid var(--portal-border); } .market-layout { grid-template-columns: minmax(0, 1fr); } .demand-aside { display: grid; grid-template-columns: minmax(0, 1fr) auto; gap: 16px 28px; } .demand-aside h3, .demand-aside p { grid-column: 1; } .demand-aside h3 br { display: none; } .demand-aside .action-button { grid-column: 2; grid-row: 2; } .demand-aside .quiet-link { grid-column: 2; grid-row: 3; } .services-layout, .news-layout { grid-template-columns: minmax(0, 1fr); gap: 28px; } .services-intro h2 br, .news-intro h2 br { display: none; } .services-intro p br { display: none; } .services-intro .quiet-link { display: inline-block; margin-left: 24px; margin-top: 0; } .cap-grid, .benefit-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } .case-grid { gap: 20px; } .cta-inner { gap: 28px; align-items: flex-start; } }
@media (max-width: 640px) { .hero { padding-top: 24px; } .hero h1 { font-size: 40px; letter-spacing: -1.3px; margin-block: 18px; } .hero-kicker { font-size: 11px; } .hero-lead { font-size: 18px; } .hero-desc { font-size: 14px; } .hero-actions { margin-top: 24px; } .hero-actions .action-button { flex: 1; gap: 10px; padding: 10px 12px; font-size: 13px; min-height: 46px; } .hero-support { margin-top: 16px; font-size: 11px; gap: 8px 16px; } .hero-visual > img { border-radius: 8px 8px 28px 8px; } .hero-visual figcaption { font-size: 9px; } .related-demand { margin-top: 14px; padding-top: 10px; } .related-job { gap: 10px; } .related-copy > b { font-size: 13px; } .related-budget { font-size: 13px; } .related-meta { font-size: 9px; gap: 4px 8px; } .related-label { font-size: 10px; } .task-strip small { font-size: 10px; } .task-strip > a { padding-inline: 12px; gap: 10px; } .task-strip b { font-size: 14px; } .task-icon { font-size: 21px; } .task-arrow { display: none; } .demand-aside { display: flex; gap: 16px; padding: 24px; } .demand-aside h3 { font-size: 25px; } .demand-aside .action-button { align-self: flex-start; } .services-intro h2, .news-intro h2 { font-size: 28px; } .services-directory { grid-template-columns: minmax(0, 1fr); } .service-item { padding-block: 18px; } .resource-grid { grid-template-columns: minmax(0, 1fr); } .resource-col, .resource-col + .resource-col { padding: 22px 0; border-left: 0; border-bottom: 1px solid var(--portal-border); } .resource-col:last-child { border-bottom: 0; } .resource-col ul { display: none; } .resource-col > p { margin: 6px 0 12px; } .studio-band { flex-wrap: wrap; padding: 24px 20px; gap: 16px; } .studio-symbol { font-size: 30px; } .studio-text { flex-basis: calc(100% - 52px); } .studio-band .action-button { margin-left: 46px; } .news-item { flex-wrap: wrap; gap: 8px; } .news-title { flex-basis: calc(100% - 100px); } .news-date { margin-left: 0; } .news-arrow { margin-left: auto; } .case-grid { grid-template-columns: minmax(0, 1fr); gap: 0; } .case-item { padding-block: 20px; } .case-item h3 { font-size: 18px; } .works-head { align-items: flex-start; gap: 12px; } .works-head h3 { font-size: 18px; } .cap-grid, .benefit-grid { grid-template-columns: minmax(0, 1fr); } .community-details summary { font-size: 13px; } .community-details summary span { display: block; margin: 4px 0 0 18px; } .stat-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px; } .stat { flex-direction: column; align-items: flex-start; padding: 12px 8px; } .stat b { font-size: 23px; } .cta-inner { flex-direction: column; padding-block: 36px; } .cta-text h2 { font-size: 30px; } .cta-steps { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px; } .cta-actions { width: 100%; gap: 16px; } }
.eco-row { display: flex; align-items: center; flex-wrap: wrap; gap: 14px 26px; margin-top: 22px; padding: 16px 20px; border: 1px solid var(--portal-border); border-radius: 10px; background: #fff; }
.eco-row > span { font-size: 11px; letter-spacing: 1px; color: var(--portal-text-3); }
.eco-row img { display: block; height: 22px; width: auto; }
.eco-row p { flex-basis: 100%; margin: 0; font-size: 12px; line-height: 1.8; color: var(--portal-text-3); }
</style>


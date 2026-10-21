<template>
  <div class="campus-home">
    <section class="creator-hero">
      <div class="container creator-hero-inner">
        <div class="creator-copy">
          <p class="creator-eyebrow"><i aria-hidden="true"></i>AIupOPC · 校园创作社区</p>
          <h1>把你的好点子，<br /><span>做成第一件作品。</span></h1>
          <p class="creator-lead">用 AI 练手艺，让作品被看见。<br />从校园出发，找到你的下一次尝试。</p>
          <div class="creator-actions">
            <el-button type="primary" size="large" @click="startCreate">开始创作 <span aria-hidden="true">↗</span></el-button>
            <el-button size="large" @click="router.push('/jobs')">找任务 <span aria-hidden="true">→</span></el-button>
          </div>
          <router-link to="/student-verify" class="verify-entry">学生认证 <span>了解认证与 AI 额度</span><span aria-hidden="true">→</span></router-link>
          <p class="creator-definition">OPC 是 One Person Company，一人公司。<br />先学会创作，再把自己的能力放进更大的可能。</p>
          <div class="creator-partners"><span>生态合作伙伴</span><img src="/partners/v2/partner-alibaba.png" alt="Alibaba" /><img src="/partners/v2/partner-qingcheng.png" alt="阿里巴巴青橙计划" /><img src="/partners/v2/partner-tmall-campus.png" alt="天猫校园" /><img src="/partners/v2/partner-qwen-office.png" alt="千问办公" /></div>
        </div>
        <figure class="creator-image">
          <img src="/campus-creator-scene.webp" width="1448" height="1086" alt="年轻创作者在工作台前讨论设计稿的概念场景" fetchpriority="high" />
          <span class="image-note">从“我想试试”，到“这是我做的”。</span>
          <figcaption>创作场景示意 · 非真实用户案例 · AI 生成</figcaption>
        </figure>
      </div>
    </section>

    <nav class="container quick-entries" aria-label="校园常用入口">
      <router-link to="/student-verify"><span class="quick-number">01</span><span><b>先完成学生认证</b><small>查看认证条件、提交与审核进度</small></span><span class="quick-arrow" aria-hidden="true">↗</span></router-link>
      <a href="#tools" @click.prevent="scrollTo('tools')"><span class="quick-number">02</span><span><b>打开 AI 工具箱</b><small>模型、智能体与创作工具</small></span><span class="quick-arrow" aria-hidden="true">↗</span></a>
      <router-link to="/jobs"><span class="quick-number">03</span><span><b>找一件想试的任务</b><small>按方向、条件与交付要求了解任务</small></span><span class="quick-arrow" aria-hidden="true">↗</span></router-link>
    </nav>

    <section class="community-section works-section">
      <div class="container">
        <div class="community-heading"><div><p class="section-kicker">作品，是最好的自我介绍</p><h2>先看看，大家在做什么。</h2></div><router-link to="/works" class="more-link">去作品广场 <span aria-hidden="true">↗</span></router-link></div>
        <div v-if="worksLoading" class="section-feedback" aria-live="polite"><el-skeleton :rows="3" /></div>
        <div v-else-if="worksFailed" class="section-feedback"><h3>作品暂时没有加载出来</h3><p>可以稍后再试，或到作品广场查看。</p><el-button @click="loadWorks">重新加载</el-button></div>
        <div v-else-if="works.length" class="home-works-grid"><WorkCard v-for="item in works" :key="item.workId" :work="item" /></div>
        <div v-else class="section-feedback empty-works"><span class="empty-mark" aria-hidden="true">+</span><div><h3>这里，等你的作品来。</h3><p>当前还没有公开作品。先整理自己的创作，再提交到作品集。</p></div><router-link to="/portfolio" class="more-link">整理我的作品 <span aria-hidden="true">→</span></router-link></div>
        <div class="section-footnote"><p>作品来自平台公开内容；标题或标签中的样例标识原样保留。</p><router-link to="/portfolio">我的作品集 →</router-link></div>
      </div>
    </section>

    <section class="community-section task-section">
      <div class="container">
        <div class="community-heading"><div><p class="section-kicker">把能力放进具体的问题</p><h2>找一件想试的任务。</h2></div><router-link to="/jobs" class="more-link">全部任务 <span aria-hidden="true">↗</span></router-link></div>
        <div class="home-task-layout">
          <div>
            <div v-if="homeLoading" class="section-feedback" aria-live="polite"><el-skeleton :rows="4" /></div>
            <div v-else-if="homeFailed" class="section-feedback"><h3>任务暂时没有加载出来</h3><p>请稍后重试，或进入任务广场查看。</p><el-button @click="loadHome">重新加载</el-button></div>
            <div v-else-if="home.jobs.length" class="home-task-list"><JobCard v-for="item in home.jobs.slice(0, 3)" :key="item.jobId" :job="item" /></div>
            <div v-else class="section-feedback"><h3>当前暂无公开任务</h3><p>可以先练习工具、整理作品，之后再来看看。</p><router-link to="/models" class="more-link">先去探索工具 →</router-link></div>
            <p class="task-note">标有“样例”的内容仅用于了解任务形式；实际条件、报名与交付要求，以发布内容为准。</p>
          </div>
          <aside class="task-start">
            <span class="task-start-mark" aria-hidden="true">→</span><h3>不着急，先找到适合自己的。</h3>
            <p>看清任务说明，确认时间与能力是否合适，再决定下一步。</p>
            <router-link to="/student-verify">查看学生认证条件 <span aria-hidden="true">↗</span></router-link>
            <router-link to="/portfolio">整理作品与经历 <span aria-hidden="true">↗</span></router-link>
            <router-link to="/jobs">了解任务与发布方式 <span aria-hidden="true">↗</span></router-link>
          </aside>
        </div>
      </div>
    </section>

    <section id="tools" class="community-section tools-section">
      <div class="container">
        <div class="community-heading"><div><p class="section-kicker">你的想法，有工具一起完成</p><h2>开始动手，从一个工具开始。</h2></div><router-link to="/developer" class="more-link">开发者中心 ↗</router-link></div>
        <div class="home-tool-grid">
          <article class="home-tool"><span class="tool-icon"><XaIcon name="model" /></span><h3>模型超市</h3><p>按需选择模型，探索适合你的创作方式。</p><ul><li v-for="item in home.models.slice(0, 3)" :key="item.modelId"><span>{{ item.displayName || item.modelName }}</span><small>{{ item.vendor }}</small></li><li v-if="!home.models.length" class="muted">在模型超市查看可用资源</li></ul><router-link to="/models" class="more-link">探索模型 →</router-link></article>
          <article class="home-tool"><span class="tool-icon tool-icon--mint"><XaIcon name="agent" /></span><h3>智能体广场</h3><p>从现有智能体中，找到帮得上忙的工具。</p><ul><li v-for="item in home.agents.slice(0, 3)" :key="item.agentId"><span>{{ item.name }}</span><small>{{ labelOf(agentCategories, item.category) }}</small></li><li v-if="!home.agents.length" class="muted">在智能体广场查看可用资源</li></ul><router-link to="/agents" class="more-link">看看智能体 →</router-link></article>
          <article class="home-tool"><span class="tool-icon tool-icon--coral"><XaIcon name="bulb" /></span><div class="tool-title"><h3>AIGC 创作台</h3><span class="availability" :class="{ ready: site.studioUrl }">{{ site.studioUrl ? '可进入' : '准备中' }}</span></div><p>{{ site.studioUrl ? '通过校园账号进入创作台，探索视频与内容创作。' : '创作台暂未开放，可以先探索模型与智能体。' }}</p><ul class="studio-capabilities"><li>文生视频</li><li>图生视频</li><li>创作与作品管理</li></ul><button v-if="site.studioUrl" type="button" class="more-link tool-enter" @click="startCreate">进入创作台 →</button><span v-else class="tool-pending">开放信息请关注社区公告</span><small class="studio-rule">具体可用能力、权限与额度以服务页面为准。</small></article>
        </div>
        <div class="tool-more"><p>需要更多资源？</p><router-link to="/compute">算力资源 ↗</router-link><router-link to="/developer">Token 与 API ↗</router-link><router-link to="/student-verify">学生认证 ↗</router-link></div>
      </div>
    </section>

    <section class="community-section base-section">
      <div class="container">
        <div class="community-heading"><div><p class="section-kicker">生态合作</p><h2>天猫校园 OPC 创业实践基地</h2><div class="base-logos"><img src="/partners/v2/partner-alibaba.png" alt="Alibaba" /><img src="/partners/v2/partner-qingcheng.png" alt="阿里巴巴青橙计划" /><img src="/partners/v2/partner-tmall-campus.png" alt="天猫校园" /><img src="/partners/v2/partner-qwen-office.png" alt="千问办公" /></div></div><router-link to="/about" class="more-link">了解社区 ↗</router-link></div>
        <div class="base-grid">
          <article><span>01</span><h3>基地带来什么</h3><p>阿里巴巴·青橙计划「天猫校园 OPC 创业实践基地」，2026 年 10 月签署合作协议：AI 导师与集中培训、1000+ 高校真实业务场景、AI 工具与算力链接、实践认定与证明。</p></article>
          <article><span>02</span><h3>社区提供什么</h3><p>学生认证与 AI 额度、任务广场与作品集、AIGC 创作台，并接入阿里云千问办公等 AI 工具。线上线下一起，把创业实践真正跑起来。</p></article>
          <article><span>03</span><h3>怎么参与</h3><p>完成学生认证，领取额度做出第一件作品；基地的集中培训、实训营与大赛会在「政策与社区动态」发布。</p></article>
        </div>
      </div>
    </section>

    <section class="container growth-section" id="journey">
      <details class="growth-map"><summary><span><small>刚开始也没关系</small><b>从学习到作品，找到自己的下一步。</b></span><span class="growth-summary-action">展开成长地图 <span aria-hidden="true">+</span></span></summary>
        <div class="growth-stages"><article v-for="stage in learnStages" :key="stage.no"><span>{{ stage.no }}</span><h3>{{ stage.title }}</h3><p>{{ stage.desc }}</p><router-link :to="stage.to" class="more-link">{{ stage.linkText }} →</router-link></article></div>
        <div class="growth-tracks"><h3>也可以从熟悉的方向出发</h3><div><span v-for="track in site.tracks" :key="track.key">{{ track.name }}</span></div><router-link to="/opc" class="more-link">了解 OPC 成长路线 →</router-link></div>
      </details>
    </section>

    <section class="community-section news-section"><div class="container"><div class="community-heading"><div><p class="section-kicker">社区里的新消息</p><h2>政策与社区动态</h2></div><router-link to="/news" class="more-link">更多资讯 ↗</router-link></div><div v-if="home.news.length" class="home-news-list"><router-link v-for="item in home.news" :key="item.newsId" :to="'/news/' + item.newsId"><span class="tag">{{ labelOf(newsCategories, item.category) || '资讯' }}</span><b>{{ item.title }}</b><time>{{ formatDate(item.publishTime) }}</time><span aria-hidden="true">↗</span></router-link></div><p v-else class="muted">{{ homeLoading ? '正在加载社区动态…' : homeFailed ? '社区动态暂未加载，请稍后进入资讯页查看。' : '当前暂无社区动态，之后再来看看。' }}</p></div></section>

    <section class="container challenge-section"><div class="challenge-note"><div><span class="preparing">筹备中</span><h2>首期 AI 创作挑战赛</h2><p>活动规则、时间与参与方式将以后续公告为准。欢迎企业和老师一起出题，把场景带进创作。</p></div><router-link to="/cooperation?type=7" class="more-link">聊聊出题与合作 ↗</router-link></div></section>
    <section class="community-join"><div class="container join-inner"><div><h2>下一件作品，从你开始。</h2><p>加入校园社区，探索工具、作品与任务。</p></div><div><el-button v-if="!userState.token" type="primary" size="large" @click="router.push('/register')">加入社区</el-button><el-button v-else type="primary" size="large" @click="router.push('/portfolio')">整理我的作品</el-button><el-button size="large" @click="router.push('/student-verify')">学生认证</el-button></div></div></section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { getHome, listWorks, type HomeData, type WorkItem } from '@/api/portal';
import JobCard from '@/components/JobCard.vue';
import WorkCard from '@/components/WorkCard.vue';
import XaIcon from '@/components/XaIcon.vue';
import { site } from '@/config/site';
import { agentCategories, labelOf, newsCategories } from '@/constants/dicts';
import { userState } from '@/store/user';
import { formatDate } from '@/utils/format';

const router = useRouter();
const homeLoading = ref(true);
const homeFailed = ref(false);
const worksLoading = ref(true);
const worksFailed = ref(false);
const home = reactive<HomeData>({ models: [], agents: [], computes: [], news: [], jobs: [] });
const works = ref<WorkItem[]>([]);
const learnStages = [
  { no: '01', title: '先了解 OPC', desc: '看懂一人公司，找到适合自己的方向。', to: '/opc', linkText: '看成长路线' },
  { no: '02', title: '用工具做一次练习', desc: '探索模型、内容创作与智能体，做出自己的尝试。', to: '/models', linkText: '打开工具箱' },
  { no: '03', title: '了解任务与协作', desc: '整理作品，读懂任务要求，再尝试报名与交付。', to: '/jobs', linkText: '去任务广场' }
];
const scrollTo = (id: string) => document.getElementById(id)?.scrollIntoView({ behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth' });
const startCreate = () => {
  if (site.studioUrl) router.push({ path: '/sso', query: { target: 'studio' } });
  else router.push('/models');
};
const loadHome = async () => {
  homeLoading.value = true;
  homeFailed.value = false;
  try {
    const res = await getHome();
    Object.assign(home, res.data);
  } catch {
    homeFailed.value = true;
  } finally {
    homeLoading.value = false;
  }
};
const loadWorks = async () => {
  worksLoading.value = true;
  worksFailed.value = false;
  try {
    const res = await listWorks({ pageNum: 1, pageSize: 3 });
    works.value = res.data.rows || [];
  } catch {
    worksFailed.value = true;
  } finally {
    worksLoading.value = false;
  }
};
onMounted(() => { void loadHome(); void loadWorks(); });
</script>

<style scoped>
.creator-hero { background: var(--page-bg); }
.creator-hero-inner { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); gap: 64px; align-items: center; padding-top: 40px; padding-bottom: 40px; }
.creator-copy { padding: 6px 0; }
.creator-eyebrow { display: flex; align-items: center; gap: 10px; font-size: 12px; letter-spacing: 1px; font-weight: 500; }
.creator-eyebrow i { width: 6px; height: 6px; border-radius: 50%; background: var(--brand-coral); }
.creator-copy h1 { margin: 18px 0 20px; font-size: clamp(38px, 3.55vw, 52px); line-height: 1.3; letter-spacing: -1.8px; }
.creator-copy h1 > span { color: var(--primary); }
.creator-lead { margin: 0; font-size: 16px; line-height: 1.9; color: var(--text-secondary); }
.creator-actions { display: flex; align-items: center; gap: 12px; margin: 24px 0 18px; }
.creator-actions .el-button { min-height: 48px; padding: 0 24px; font-size: 14px; }
.creator-actions .el-button span { margin-left: 20px; }
.verify-entry { display: inline-flex; align-items: center; gap: 10px; font-size: 12px; color: var(--primary); }
.verify-entry > span:first-child { color: var(--text-muted); }
.creator-definition { margin: 18px 0 0; font-size: 10px; line-height: 1.9; color: var(--text-muted); }
.creator-image { position: relative; margin: 0; padding-bottom: 22px; }
.creator-image > img { display: block; width: 100%; height: 410px; object-fit: cover; object-position: center; border-radius: 10px 10px 48px 10px; background: #e9ebe2; }
.creator-image figcaption { position: absolute; left: 0; bottom: 0; color: var(--text-muted); font-size: 10px; letter-spacing: .4px; }
.image-note { position: absolute; left: -20px; bottom: 54px; background: #f4b292; color: #5a3e30; font-size: 12px; padding: 10px 18px; transform: rotate(-3deg); border-radius: 3px; }
.quick-entries { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); padding-top: 4px; padding-bottom: 4px; }
.quick-entries > a { display: flex; align-items: center; gap: 18px; padding: 24px 28px 24px 0; border-bottom: 1px solid var(--border); min-width: 0; }
.quick-entries > a + a { padding-left: 28px; }
.quick-number { color: #ae5a45; font-size: 10px; font-family: var(--portal-mono); }
.quick-entries b, .quick-entries small { display: block; }
.quick-entries b { font-size: 15px; }
.quick-entries small { margin-top: 4px; font-size: 11px; color: var(--text-muted); }
.quick-arrow { margin-left: auto; color: var(--primary); }
.quick-entries > a:hover b { color: var(--primary); }
.community-section { padding: 56px 0; }
.community-heading { display: flex; align-items: flex-end; justify-content: space-between; gap: 24px; margin-bottom: 28px; }
.section-kicker { margin: 0 0 10px; color: var(--text-muted); font-size: 12px; }
.community-heading h2 { margin: 0; font-size: 29px; letter-spacing: -.8px; line-height: 1.4; }
.community-heading > .more-link { font-size: 13px; flex-shrink: 0; }
.home-works-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 28px; }
.section-feedback { padding: 32px; min-height: 220px; display: flex; align-items: flex-start; flex-direction: column; justify-content: center; background: var(--surface-subtle); border: 1px solid var(--border); border-radius: 8px; }
.section-feedback h3 { margin: 0 0 10px; font-size: 19px; }
.section-feedback p { margin: 0 0 18px; font-size: 14px; line-height: 1.8; color: var(--text-secondary); }
.empty-works { flex-direction: row; align-items: center; gap: 28px; border-style: dashed; }
.empty-works .more-link { margin-left: auto; flex-shrink: 0; font-size: 13px; }
.empty-works p { margin: 0; }
.empty-mark { color: #a4b5a7; font-size: 52px; line-height: 1; font-weight: 300; }
.section-footnote { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 12px; margin-top: 20px; font-size: 11px; color: var(--text-muted); }
.section-footnote p { margin: 0; }
.section-footnote a { color: var(--primary); }
.task-section { background: var(--mint-soft); }
.home-task-layout { display: grid; grid-template-columns: minmax(0, 1fr) 280px; gap: 36px; align-items: start; }
.home-task-list { display: grid; gap: 12px; }
.task-note { margin: 16px 0 0; color: var(--text-muted); font-size: 11px; line-height: 1.8; }
.task-start { padding: 12px 0 0; }
.task-start-mark { color: #4a7864; font-size: 28px; }
.task-start h3 { margin: 14px 0 12px; font-size: 20px; line-height: 1.6; }
.task-start p { margin: 0 0 22px; color: var(--text-secondary); font-size: 13px; line-height: 1.9; }
.task-start a { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 12px 0; font-size: 12px; border-top: 1px solid #cbd9cb; }
.task-start a:hover { color: var(--primary); }
.tools-section { background: var(--surface); }
.home-tool-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 40px; }
.home-tool { min-width: 0; display: flex; flex-direction: column; align-items: flex-start; padding: 24px 0 8px; border-top: 1px solid var(--border); }
.tool-icon { display: grid; place-items: center; width: 38px; height: 38px; color: var(--primary); font-size: 22px; margin-bottom: 16px; }
.tool-icon--mint { color: var(--brand-teal); }
.tool-icon--coral { color: #b5654c; }
.home-tool h3 { margin: 0; font-size: 20px; line-height: 1.5; }
.home-tool > p { font-size: 13px; line-height: 1.85; color: var(--text-secondary); margin: 8px 0 20px; }
.home-tool ul { list-style: none; margin: 0 0 24px; padding: 0; width: 100%; }
.home-tool li { display: flex; align-items: center; justify-content: space-between; gap: 12px; font-size: 12px; padding: 10px 0; border-bottom: 1px solid var(--border); min-width: 0; }
.home-tool li > span { min-width: 0; white-space: nowrap; text-overflow: ellipsis; overflow: hidden; }
.home-tool li > small { color: var(--text-muted); flex-shrink: 0; font-size: 10px; }
.home-tool > .more-link, .tool-pending { margin-top: auto; font-size: 13px; }
.tool-enter { background: transparent; border: 0; padding: 0; font-family: inherit; cursor: pointer; }
.tool-title { display: flex; align-items: center; flex-wrap: wrap; gap: 10px; }
.availability { padding: 2px 6px; border-radius: 3px; font-size: 10px; color: var(--warning); background: #fbf1df; }
.availability.ready { color: #3f7157; background: var(--mint-soft); }
.tool-pending { color: var(--text-muted); }
.studio-rule { display: block; margin-top: 12px; font-size: 10px; color: var(--text-muted); line-height: 1.8; }
.tool-more { display: flex; align-items: center; flex-wrap: wrap; gap: 18px 28px; border-top: 1px solid var(--border); margin-top: 32px; padding-top: 22px; font-size: 12px; }
.tool-more p { margin: 0; color: var(--text-muted); }
.tool-more a:hover { color: var(--primary); }
.growth-section { padding-top: 40px; padding-bottom: 0; }
.growth-map { border-top: 1px solid var(--border); border-bottom: 1px solid var(--border); }
.growth-map > summary { display: flex; justify-content: space-between; align-items: center; gap: 24px; list-style: none; cursor: pointer; padding: 24px 0; }
.growth-map > summary::-webkit-details-marker { display: none; }
.growth-map summary small { display: block; color: var(--text-muted); font-size: 11px; margin-bottom: 6px; }
.growth-map summary b { font-size: 20px; }
.growth-summary-action { display: flex; align-items: center; gap: 24px; font-size: 12px; color: var(--primary); }
.growth-summary-action span { font-size: 22px; }
.growth-map[open] .growth-summary-action span { transform: rotate(45deg); }
.growth-stages { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 32px; padding: 8px 0 28px; }
.growth-stages article > span { color: #aa654d; font-size: 12px; }
.growth-stages h3 { margin: 10px 0; font-size: 17px; }
.growth-stages p { font-size: 13px; line-height: 1.8; color: var(--text-secondary); margin: 0 0 14px; }
.growth-stages .more-link { font-size: 12px; }
.growth-tracks { padding: 20px 0 28px; border-top: 1px solid var(--border); }
.growth-tracks h3 { font-size: 15px; margin: 0 0 14px; }
.growth-tracks > div { display: flex; flex-wrap: wrap; gap: 12px 28px; margin-bottom: 18px; font-size: 12px; color: var(--text-secondary); }
.growth-tracks .more-link { font-size: 12px; }
.home-news-list { display: grid; }
.home-news-list > a { display: flex; align-items: center; gap: 18px; padding: 18px 0; border-top: 1px solid var(--border); }
.home-news-list b { font-size: 14px; font-weight: 500; flex: 1; min-width: 0; }
.home-news-list time { font-size: 11px; color: var(--text-muted); flex-shrink: 0; }
.home-news-list a:hover b { color: var(--primary); }
.challenge-section { padding-bottom: 48px; }
.challenge-note { display: flex; align-items: center; justify-content: space-between; gap: 40px; border-top: 1px solid var(--border); padding-top: 28px; }
.preparing { color: var(--warning); font-size: 10px; background: #fbf1df; padding: 3px 6px; border-radius: 3px; }
.challenge-note h2 { margin: 12px 0 10px; font-size: 21px; }
.challenge-note p { max-width: 760px; font-size: 13px; line-height: 1.9; margin: 0; color: var(--text-secondary); }
.challenge-note > .more-link { font-size: 12px; flex-shrink: 0; }
.community-join { background: #edece3; }
.join-inner { padding-top: 36px; padding-bottom: 36px; display: flex; align-items: center; justify-content: space-between; gap: 28px; }
.join-inner h2 { font-size: 26px; margin: 0 0 8px; }
.join-inner p { color: var(--text-secondary); font-size: 13px; margin: 0; }
.join-inner > div:last-child { display: flex; flex-wrap: wrap; gap: 12px; }
@media (max-width: 1100px) {
  .creator-hero-inner { gap: 40px; }
  .creator-copy h1 { font-size: 40px; }
  .creator-image > img { height: 390px; }
  .quick-entries > a { padding-right: 16px; gap: 12px; }
  .quick-entries > a + a { padding-left: 16px; }
  .quick-entries small { font-size: 10px; }
  .quick-entries b { font-size: 13px; }
  .home-tool-grid { gap: 28px; }
}
@media (max-width: 860px) {
  .creator-hero-inner { gap: 28px; grid-template-columns: minmax(0, 1fr) minmax(0, .9fr); }
  .creator-copy h1 { font-size: 34px; }
  .creator-lead { font-size: 14px; }
  .creator-actions .el-button { padding: 0 16px; font-size: 13px; }
  .creator-actions .el-button span { margin-left: 12px; }
  .creator-image > img { height: 350px; }
  .image-note { left: -12px; font-size: 10px; padding: 8px 12px; }
  .home-works-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 20px; }
  .home-task-layout { grid-template-columns: minmax(0, 1fr); gap: 20px; }
  .task-start { padding: 8px 0 0; }
  .task-start-mark { display: none; }
  .task-start h3 { font-size: 18px; }
  .task-start a { max-width: 480px; }
  .home-tool-grid { gap: 24px; grid-template-columns: minmax(0, 1fr); }
  .home-tool { padding: 24px 0; }
  .home-tool > p { margin-bottom: 8px; }
  .home-tool ul { margin-bottom: 16px; }
  .home-tool li { max-width: 600px; }
  .tool-icon { margin-bottom: 10px; }
  .challenge-note { flex-wrap: wrap; gap: 20px; }
}
@media (max-width: 640px) {
  .creator-hero-inner { padding-top: 28px; padding-bottom: 28px; grid-template-columns: minmax(0, 1fr); gap: 24px; }
  .creator-copy { padding: 0; }
  .creator-copy h1 { margin: 16px 0; font-size: 38px; line-height: 1.3; letter-spacing: -1.5px; }
  .creator-lead { font-size: 14px; }
  .creator-actions { margin: 20px 0 16px; }
  .creator-actions .el-button { min-height: 46px; flex: 1; }
  .creator-definition { margin-top: 14px; }
  .creator-image > img { height: 275px; object-position: center; border-radius: 8px 8px 32px 8px; }
  .creator-image figcaption { font-size: 9px; }
  .image-note { left: -8px; bottom: 44px; }
  .quick-entries { grid-template-columns: minmax(0, 1fr); padding-top: 0; padding-bottom: 0; }
  .quick-entries > a, .quick-entries > a + a { padding: 16px 0; gap: 16px; }
  .quick-entries b { font-size: 14px; }
  .quick-entries small { font-size: 10px; }
  .community-section { padding: 36px 0; }
  .community-heading { align-items: flex-start; flex-direction: column; gap: 14px; margin-bottom: 24px; }
  .community-heading h2 { font-size: 25px; }
  .section-kicker { font-size: 11px; margin-bottom: 8px; }
  .community-heading > .more-link { font-size: 12px; }
  .home-works-grid { grid-template-columns: minmax(0, 1fr); gap: 22px; }
  .section-feedback { padding: 24px 20px; min-height: 200px; }
  .section-feedback h3 { font-size: 18px; }
  .section-feedback p { font-size: 13px; }
  .empty-works { flex-wrap: wrap; justify-content: flex-start; gap: 16px; }
  .empty-works .more-link { margin-left: 0; }
  .empty-mark { display: none; }
  .section-footnote { font-size: 10px; }
  .growth-section { padding-top: 28px; }
  .growth-map summary b { font-size: 17px; }
  .growth-map > summary { flex-wrap: wrap; gap: 12px; padding: 20px 0; }
  .growth-summary-action { gap: 12px; font-size: 11px; }
  .growth-stages { grid-template-columns: minmax(0, 1fr); gap: 24px; }
  .growth-tracks > div { gap: 12px 20px; }
  .home-news-list > a { flex-wrap: wrap; gap: 10px; }
  .home-news-list b { flex-basis: calc(100% - 90px); }
  .home-news-list time { margin-left: 0; }
  .home-news-list > a > span:last-child { margin-left: auto; }
  .challenge-section { padding-bottom: 32px; }
  .join-inner { flex-direction: column; align-items: flex-start; padding-top: 28px; padding-bottom: 28px; gap: 20px; }
  .join-inner h2 { font-size: 24px; }
}
@media (max-width: 360px) { .creator-copy h1 { font-size: 32px; } .creator-image > img { height: 245px; } }
.base-section { padding: 48px 0; background: #f3f7fb; }
.base-logos { display: flex; align-items: center; flex-wrap: wrap; gap: 24px; margin-top: 14px; }
.base-logos img { display: block; height: 26px; width: auto; }
.creator-partners { display: flex; align-items: center; flex-wrap: wrap; gap: 14px 20px; margin-top: 22px; padding-top: 18px; border-top: 1px solid var(--border); }
.creator-partners > span { font-size: 11px; letter-spacing: 1px; color: var(--text-muted); }
.creator-partners img { display: block; height: 22px; width: auto; }
.base-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 20px; }
.base-grid article { padding: 24px; border: 1px solid var(--border); border-radius: 12px; background: #fff; }
.base-grid article > span { font-size: 12px; letter-spacing: 1px; color: var(--primary); }
.base-grid h3 { margin: 8px 0; font-size: 17px; }
.base-grid p { margin: 0; font-size: 13px; line-height: 1.9; color: var(--text-secondary); }
@media (max-width: 760px) { .base-grid { grid-template-columns: minmax(0, 1fr); } }
</style>


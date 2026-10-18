<template>
  <div class="home">
    <section class="hero">
      <div class="container hero-inner">
        <div class="hero-text">
          <span class="hero-kicker"><i></i>面向高校学生的 AI 创业社区</span>
          <h1>
            <span>用 AI，</span>
            <span class="hero-accent">一个人也能是一家公司</span>
          </h1>
          <p class="hero-desc">{{ site.description }}</p>
          <div class="hero-actions">
            <el-button type="primary" size="large" @click="router.push(userState.token ? '/user' : '/register')">
              {{ userState.token ? '进入个人中心' : '免费加入社区' }}
            </el-button>
            <el-button size="large" class="btn-outline-blue" @click="router.push('/jobs')">去任务广场</el-button>
            <a class="hero-link" href="#journey" @click.prevent="scrollTo('journey')">看成长路径 →</a>
          </div>
        </div>

        <div class="hero-panel">
          <div class="hero-panel-logo"><img :src="logo" :alt="site.name" /></div>
          <ol class="hero-journey">
            <li v-for="item in site.journey" :key="item.step">
              <b>{{ item.step }}</b>
              <span>
                <em>{{ item.title }}</em>
                <small>{{ item.desc }}</small>
              </span>
            </li>
          </ol>
          <router-link to="/student-verify" class="hero-panel-foot">学生认证后，模型调用与视频生成额度免费领 →</router-link>
        </div>
      </div>

      <div class="hero-skyline">
        <XaSkyline class="skyline-main" />
        <div class="skyline-water">
          <XaSkyline class="skyline-reflect" :sun="false" :birds="false" :hills="false" />
        </div>
      </div>
    </section>

    <section id="journey" class="section section--white">
      <div class="container">
        <SectionTitle seal="学" title="OPC 学习地图" desc="从看懂到接单，三个阶段带你入门" center />
        <div class="grid grid-3">
          <div v-for="stage in learnStages" :key="stage.no" class="card card--lift stage-card">
            <span class="stage-no">{{ stage.no }}</span>
            <h3>{{ stage.title }}</h3>
            <p>{{ stage.desc }}</p>
            <ul>
              <li v-for="point in stage.points" :key="point">{{ point }}</li>
            </ul>
            <router-link :to="stage.to" class="more-link">{{ stage.linkText }} →</router-link>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <SectionTitle seal="练" title="AI 工具箱" desc="社区把工具备好，学生认证后领额度，边学边练" center />
        <div class="grid grid-3">
          <div class="card product-col">
            <div class="product-head">
              <span class="product-icon"><XaIcon name="model" /></span>
              <div>
                <h3>模型超市</h3>
                <p>一个账号调用主流大模型</p>
              </div>
            </div>
            <ul>
              <li v-for="item in home.models.slice(0, 4)" :key="item.modelId">
                <span>{{ item.displayName || item.modelName }}</span>
                <em>{{ item.vendor }}</em>
              </li>
              <li v-if="!home.models.length" class="muted">模型持续上架中</li>
            </ul>
            <router-link to="/models" class="more-link">进入模型超市 →</router-link>
          </div>

          <div class="card product-col">
            <div class="product-head">
              <span class="product-icon"><XaIcon name="agent" /></span>
              <div>
                <h3>智能体广场</h3>
                <p>现成的智能体，点开就能用</p>
              </div>
            </div>
            <ul>
              <li v-for="item in home.agents.slice(0, 4)" :key="item.agentId">
                <span>{{ item.name }}</span>
                <em>{{ labelOf(agentCategories, item.category) }}</em>
              </li>
              <li v-if="!home.agents.length" class="muted">智能体持续上架中</li>
            </ul>
            <router-link to="/agents" class="more-link">进入智能体广场 →</router-link>
          </div>

          <div class="card product-col">
            <div class="product-head">
              <span class="product-icon"><XaIcon name="bulb" /></span>
              <div>
                <h3>AIGC 视频创作<span class="chip chip-soon">开放中</span></h3>
                <p>一句话生成短视频，攒作品集素材</p>
              </div>
            </div>
            <ul>
              <li><span>文生视频</span><em>提示词直接出片</em></li>
              <li><span>图生视频</span><em>让自己的设计动起来</em></li>
              <li><span>作品沉淀</span><em>成片自动存进作品库</em></li>
            </ul>
            <span class="muted">面向已认证学生开放，正在准备中</span>
          </div>
        </div>
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <SectionTitle seal="道" title="选一条赛道" desc="课程、任务和比赛都按赛道归类，找到同路的人" center />
        <div class="grid grid-4">
          <div v-for="track in site.tracks" :key="track.key" class="card card--lift track-card">
            <span class="track-icon"><XaIcon :name="track.icon" /></span>
            <h3>{{ track.name }}</h3>
            <p>{{ track.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <SectionTitle
          seal="接"
          title="任务广场"
          desc="企业和老师发布的真实任务，接单攒作品、挣第一笔钱"
          more-to="/jobs"
          more-text="全部任务"
        />
        <div v-if="home.jobs.length" class="job-list">
          <JobCard v-for="item in home.jobs" :key="item.jobId" :job="item" />
        </div>
        <el-empty v-else-if="!loading" description="任务正在征集，敬请关注" />
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <div class="card challenge">
          <div class="challenge-text">
            <span class="chip chip-soon">筹备中</span>
            <h2>首期 AI 创作挑战赛</h2>
            <p>命题创作，用社区的模型和视频工具完成作品。优秀作品会放上社区首页，也会留在你自己的作品集里。</p>
            <p class="muted">企业和老师也可以来出题，把真实需求变成赛题。</p>
          </div>
          <div class="challenge-actions">
            <el-button type="primary" size="large" @click="router.push('/cooperation?type=7')">我要出题 / 合作</el-button>
            <el-button size="large" class="btn-outline-blue" @click="router.push(userState.token ? '/user' : '/register')">
              先加入社区
            </el-button>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <SectionTitle seal="讯" title="政策风向标" desc="大学生创业、一人公司扶持政策与社区动态" more-to="/news" more-text="更多资讯" />
        <div v-if="home.news.length" class="card news-panel">
          <router-link v-for="item in home.news" :key="item.newsId" :to="`/news/${item.newsId}`" class="news-item">
            <span class="tag">{{ labelOf(newsCategories, item.category) || '资讯' }}</span>
            <span class="news-title">{{ item.title }}</span>
            <span class="muted news-date">{{ formatDate(item.publishTime) }}</span>
          </router-link>
        </div>
        <el-empty v-else-if="!loading" description="暂无资讯" />
      </div>
    </section>

    <section class="cta">
      <div class="container cta-inner">
        <div class="cta-text">
          <h2>三步加入社区</h2>
          <ol class="cta-steps">
            <li v-for="step in joinSteps" :key="step.title">
              <b>{{ step.title }}</b>
              <span>{{ step.desc }}</span>
            </li>
          </ol>
          <p>在校学生免费，认证通过后发放 AI 额度</p>
        </div>
        <div class="cta-actions">
          <el-button size="large" class="cta-primary" @click="router.push('/register')">免费加入</el-button>
          <el-button size="large" class="cta-ghost" @click="router.push('/student-verify')">学生认证</el-button>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { getHome, type HomeData } from '@/api/portal';
import logo from '@/assets/logo.svg';
import JobCard from '@/components/JobCard.vue';
import SectionTitle from '@/components/SectionTitle.vue';
import XaIcon from '@/components/XaIcon.vue';
import XaSkyline from '@/components/XaSkyline.vue';
import { site } from '@/config/site';
import { agentCategories, labelOf, newsCategories } from '@/constants/dicts';
import { userState } from '@/store/user';
import { formatDate } from '@/utils/format';

const router = useRouter();
const loading = ref(true);
const home = reactive<HomeData>({ models: [], agents: [], computes: [], news: [], jobs: [] });

/** 首页的学习地图：三个阶段，每段都落到站内一个能点进去的页面 */
const learnStages = [
  {
    no: '01',
    title: '认知：什么是 OPC',
    desc: '先看懂 AI 时代的“超级个体”，想清楚自己能做什么',
    points: ['一人公司到底是什么', '哪些方向适合学生起步', '别人是怎么做成的'],
    to: '/opc',
    linkText: '看成长路线'
  },
  {
    no: '02',
    title: '工具：用 AI 一人成军',
    desc: '把大模型、视频生成、智能体用起来，一个人顶一个小团队',
    points: ['写作、编程、做方案', '图片与短视频创作', '用智能体把活自动化'],
    to: '/models',
    linkText: '进工具箱'
  },
  {
    no: '03',
    title: '变现：接到第一单',
    desc: '从作品集到报价交付，完整跑通一次真实协作',
    points: ['先攒出自己的作品集', '在任务广场接单', '学会报价和交付'],
    to: '/jobs',
    linkText: '去接任务'
  }
];

const joinSteps = [
  { title: '注册账号', desc: '手机号或邮箱注册，一分钟搞定' },
  { title: '学生认证', desc: '填学信网在线验证码，1—2 个工作日审核' },
  { title: '领取额度', desc: '认证通过后领 AI 额度，开始练手' }
];

const scrollTo = (id: string) => document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' });

onMounted(async () => {
  try {
    const res = await getHome();
    Object.assign(home, res.data);
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    loading.value = false;
  }
});
</script>

<style scoped>
.hero {
  position: relative;
  overflow: hidden;
  background:
    radial-gradient(900px 420px at 80% 12%, rgba(232, 69, 60, 0.1), transparent 62%),
    radial-gradient(700px 360px at 5% 90%, rgba(15, 155, 138, 0.06), transparent 60%),
    linear-gradient(180deg, #fffdf9 0%, #f4f8ff 100%);
}

.hero-inner {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: 1.2fr 0.8fr;
  align-items: center;
  gap: 48px;
  padding-top: 60px;
}

.hero-kicker {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 14px;
  border-radius: 999px;
  font-size: 13px;
  color: var(--c-primary);
  background: rgba(255, 255, 255, 0.75);
  border: 1px solid rgba(42, 109, 244, 0.22);
}

.hero-kicker i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--c-primary);
}

.hero h1 {
  margin: 22px 0 16px;
  font-family: var(--portal-display);
  font-size: 50px;
  line-height: 1.22;
  letter-spacing: 3px;
  color: var(--portal-text);
}

.hero h1 span {
  display: block;
}

.hero-accent {
  color: var(--c-primary);
}

.hero-slogan {
  margin: 0 0 12px;
  font-size: 18px;
  font-weight: 600;
  letter-spacing: 3px;
  color: var(--c-mint);
}

.hero-desc {
  max-width: 620px;
  margin: 0 0 30px;
  font-size: 16px;
  line-height: 1.9;
  color: var(--portal-text-2);
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
}

.btn-outline-blue {
  color: var(--c-mint);
  border-color: var(--c-mint);
  background: transparent;
}

.btn-outline-blue:hover,
.btn-outline-blue:focus {
  color: #fff;
  border-color: var(--c-mint);
  background: var(--c-mint);
}

.hero-link {
  margin-left: 6px;
  font-weight: 600;
  color: var(--c-primary);
}

.hero-panel {
  position: relative;
  padding: 24px 26px 22px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid var(--portal-border);
  box-shadow: var(--portal-shadow);
  outline: 1px solid rgba(27, 79, 208, 0.12);
  outline-offset: -8px;
}

.hero-panel-logo {
  padding: 6px 0 18px;
  text-align: center;
  border-bottom: 1px dashed var(--portal-border);
}

.hero-panel-logo img {
  height: 112px;
  max-width: 100%;
}

.hero-panel-foot {
  display: block;
  margin-top: 12px;
  padding: 10px;
  border-radius: 8px;
  text-align: center;
  font-size: 13px;
  letter-spacing: 1px;
  color: #fff;
  background: linear-gradient(90deg, var(--c-primary-deep), var(--c-primary));
}

.hero-skyline {
  position: relative;
  margin-top: 18px;
  color: var(--c-primary);
}

.skyline-main {
  height: 190px;
}

.skyline-water {
  position: relative;
  height: 70px;
  overflow: hidden;
}

.skyline-water::after {
  content: '';
  position: absolute;
  inset: 0;
  background: repeating-linear-gradient(180deg, transparent 0 7px, rgba(255, 253, 249, 0.75) 7px 9px);
}

.skyline-reflect {
  height: 190px;
  transform: scaleY(-1);
  transform-origin: top;
  margin-top: 190px;
  opacity: 0.16;
}

.job-list {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 12px;
}

.product-col {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 22px;
}

.product-head {
  display: flex;
  gap: 14px;
}

.product-icon {
  width: 46px;
  height: 46px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 12px;
  font-size: 24px;
  color: #fff;
  background: linear-gradient(135deg, var(--c-mint), var(--c-mint-deep));
}

.product-head h3 {
  margin: 0 0 4px;
  font-family: var(--portal-display);
  font-size: 19px;
}

.product-head p {
  margin: 0;
  font-size: 13px;
  color: var(--portal-text-2);
}

.product-col ul {
  margin: 0;
  padding: 0;
  list-style: none;
  display: grid;
  gap: 2px;
}

.product-col li {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 9px 0;
  font-size: 14px;
  border-bottom: 1px dashed var(--portal-border);
}

.product-col li span {
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.product-col li em {
  flex-shrink: 0;
  font-style: normal;
  font-size: 13px;
  color: var(--portal-text-3);
}

.product-col .more-link {
  margin-top: auto;
}

.news-panel {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 36px;
  padding: 8px 24px;
}

.news-panel:hover {
  box-shadow: none;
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

.cta {
  color: #fff;
  background:
    radial-gradient(600px 260px at 90% 0%, rgba(120, 214, 255, 0.22), transparent 60%),
    linear-gradient(118deg, var(--c-primary-dark), var(--c-primary-deep) 50%, var(--c-primary));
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
  background: #fff2ea;
  border-color: #fff2ea;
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
    max-width: 520px;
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
}


@media (max-width: 640px) {
.hero h1 {
    font-size: 32px;
    letter-spacing: 1px;
  }

  .hero-slogan {
    font-size: 15px;
    letter-spacing: 1px;
  }

  .skyline-main {
    height: 130px;
  }
}

/* 首页右侧面板里的成长路径 */
.hero-journey {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  gap: 10px;
}

.hero-journey li {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.hero-journey b {
  flex-shrink: 0;
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border-radius: 10px;
  font-size: 15px;
  color: #fff;
  background: linear-gradient(135deg, var(--c-primary), var(--c-mint));
}

.hero-journey span {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.hero-journey em {
  font-style: normal;
  font-size: 14px;
  font-weight: 600;
  color: var(--portal-text);
}

.hero-journey small {
  font-size: 12px;
  color: var(--portal-text-3);
}

/* 学习地图 */
.stage-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 26px 24px;
}

.stage-no {
  font-family: var(--portal-display);
  font-size: 26px;
  font-weight: 700;
  color: var(--c-primary);
  opacity: 0.35;
}

.stage-card h3 {
  margin: 0;
  font-size: 18px;
}

.stage-card > p {
  margin: 0;
  color: var(--portal-text-2);
  line-height: 1.7;
}

.stage-card ul {
  margin: 4px 0 8px;
  padding-left: 18px;
  font-size: 14px;
  line-height: 1.9;
  color: var(--portal-text-2);
}

.stage-card .more-link {
  margin-top: auto;
}

/* 赛道 */
.track-card {
  padding: 24px 20px;
  text-align: center;
}

.track-icon {
  width: 48px;
  height: 48px;
  margin: 0 auto 12px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  font-size: 24px;
  color: var(--c-primary);
  background: var(--c-soft);
}

.track-card h3 {
  margin: 0 0 6px;
  font-size: 16px;
}

.track-card p {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--portal-text-3);
}

/* 挑战赛 */
.challenge {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  padding: 32px 36px;
  background: linear-gradient(120deg, var(--c-soft), #fff 62%);
}

.challenge-text h2 {
  margin: 10px 0 12px;
  font-size: 26px;
}

.challenge-text p {
  max-width: 640px;
  margin: 0 0 6px;
  line-height: 1.8;
  color: var(--portal-text-2);
}

.challenge-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
  flex-shrink: 0;
}

/* “开放中 / 筹备中”小标 */
.chip-soon {
  margin-left: 8px;
  color: var(--c-accent);
  background: var(--c-accent-soft);
  border-color: transparent;
}

@media (max-width: 860px) {
  .challenge {
    flex-direction: column;
    align-items: flex-start;
    padding: 26px 22px;
  }

  .challenge-actions {
    width: 100%;
    flex-direction: row;
  }
}
</style>

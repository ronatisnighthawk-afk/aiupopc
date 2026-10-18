<template>
  <div class="opc-page">
    <PageHero
      kicker="OPC · One Person Company · 一人公司"
      title="从学生到一个人的公司"
      desc="不用等毕业，也不用先凑一个团队。把 AI 工具用熟，一个人就能接活、交付、拿到报酬。"
    >
      <div class="hero-btns">
        <el-button size="large" class="hero-btn" @click="openApply">加入社区</el-button>
        <el-button size="large" class="hero-btn hero-btn--ghost" @click="scrollTo('route')">看成长路线</el-button>
      </div>
    </PageHero>

    <section class="section">
      <div class="container">
        <SectionTitle seal="解" title="什么是 OPC" desc="一个人，一家公司，靠 AI 把一个人的产能放大" />
        <div class="grid grid-3">
          <div v-for="item in traits" :key="item.title" class="card trait-card">
            <span class="trait-icon"><XaIcon :name="item.icon" /></span>
            <h3>{{ item.title }}</h3>
            <p>{{ item.desc }}</p>
          </div>
        </div>
        <p class="note muted">
          OPC 不等于"注册一家公司"。先以个人身份接活、攒作品，等收入稳定了再考虑登记注册，是更稳妥的顺序。
        </p>
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <SectionTitle seal="宜" title="为什么学生现在适合做" center />
        <div class="grid grid-3">
          <div v-for="item in reasons" :key="item.title" class="card reason-card">
            <h3>{{ item.title }}</h3>
            <p>{{ item.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <section id="route" class="section">
      <div class="container">
        <SectionTitle seal="路" title="成长路线" desc="五步走，每一步都有具体要做的事" center />
        <ol class="route">
          <li v-for="(item, index) in route" :key="item.step">
            <span class="route-step">{{ item.step }}</span>
            <div class="route-body">
              <h3>{{ item.title }}</h3>
              <p>{{ item.desc }}</p>
              <ul>
                <li v-for="todo in item.todos" :key="todo">{{ todo }}</li>
              </ul>
              <router-link v-if="item.to" :to="item.to" class="more-link">{{ item.linkText }} →</router-link>
            </div>
            <i v-if="index < route.length - 1" class="route-line"></i>
          </li>
        </ol>
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <SectionTitle seal="册" title="真要注册一人公司，需要准备什么" desc="下面是通用流程，各地要求不同，以当地市场监管部门的口径为准" />
        <div class="grid grid-2">
          <div v-for="item in registerSteps" :key="item.title" class="card register-card">
            <b>{{ item.title }}</b>
            <p>{{ item.desc }}</p>
          </div>
        </div>
        <p class="note muted">
          社区会把各地针对一人公司和大学生创业的扶持政策整理到「政策风向标」，包括注册补贴、税费优惠和创业担保贷款。
        </p>
      </div>
    </section>

    <section class="apply-band">
      <div class="container apply-band-inner">
        <div>
          <h2>先加入社区，再慢慢走</h2>
          <p>填一份简单的信息，说说你想做的方向。审核通过后开通学生认证和 AI 额度。</p>
        </div>
        <el-button size="large" class="apply-band-btn" @click="openApply">加入社区</el-button>
      </div>
    </section>

    <OpcApplyDialog v-model="applyVisible" />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import OpcApplyDialog from '@/components/OpcApplyDialog.vue';
import PageHero from '@/components/PageHero.vue';
import SectionTitle from '@/components/SectionTitle.vue';
import XaIcon from '@/components/XaIcon.vue';
import { useLoginGate } from '@/composables/useLoginGate';

const requireLogin = useLoginGate();
const applyVisible = ref(false);

const openApply = () => {
  if (requireLogin('请先登录后再提交加入申请')) {
    applyVisible.value = true;
  }
};

const scrollTo = (id: string) => document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' });

const traits = [
  { icon: 'users', title: '一个人就是全公司', desc: '策划、设计、开发、交付、对账，都由你自己完成，AI 负责把重复的活干掉。' },
  { icon: 'money', title: '启动成本很低', desc: '一台电脑加几个 AI 工具就能开工，不用囤货、不用租办公室、不用先招人。' },
  { icon: 'link', title: '靠作品接活', desc: '客户看的是你交付过什么，而不是你多大、在哪所学校，作品集就是你的简历。' }
];

const reasons = [
  { title: '时间是你的本钱', desc: '在校期间试错成本最低，做砸了也只是少睡几晚，工作以后反而很难有这种时间。' },
  { title: 'AI 抹平了工具差距', desc: '过去要练很久的技能，现在能用工具快速做到及格线，起步不再被经验卡住。' },
  { title: '真实交付最值钱', desc: '一次真实的付费交付，比十份课程证书更能说明问题，求职和创业都用得上。' }
];

const route = [
  {
    step: '学',
    title: '弄清楚自己能做什么',
    desc: '先看懂 OPC 是怎么回事，选一条自己感兴趣、又有需求的赛道。',
    todos: ['走完学习地图第一阶段', '选一条赛道，锁定方向', '找两三个同赛道的同学互相催进度'],
    to: '/news',
    linkText: '看政策与案例'
  },
  {
    step: '练',
    title: '把 AI 工具用到熟',
    desc: '用社区发放的额度反复练，练到能稳定产出可交付的东西。',
    todos: ['模型超市里挑常用模型', '用 AIGC 做几条短视频', '把重复流程做成智能体'],
    to: '/models',
    linkText: '进工具箱'
  },
  {
    step: '赛',
    title: '用比赛逼自己出作品',
    desc: '命题创作有截止时间，是最容易出作品的方式，也方便被人看见。',
    todos: ['报名社区挑战赛', '按赛题完整做一件作品', '作品沉淀进作品集'],
    to: '',
    linkText: ''
  },
  {
    step: '接',
    title: '接第一个真实任务',
    desc: '从小任务开始，把报价、沟通、交付、验收这一整套走通一次。',
    todos: ['在任务广场挑合适的任务', '报名时附上作品集', '按约交付并收款'],
    to: '/jobs',
    linkText: '去任务广场'
  },
  {
    step: '创',
    title: '让它变成一份事业',
    desc: '有稳定客户以后，再考虑注册主体、开票、签合同这些正式的事。',
    todos: ['积累稳定的客户来源', '了解一人公司注册与税务', '按需要办理登记注册'],
    to: '',
    linkText: ''
  }
];

const registerSteps = [
  { title: '想好主体类型', desc: '常见的是个体工商户和一人有限责任公司。前者手续简单、成本低；后者更正式，适合要签合同、开发票的业务。' },
  { title: '准备名称和经营范围', desc: '核名之前多备几个名字，经营范围按实际业务填，例如设计服务、软件开发、广告制作等。' },
  { title: '办理登记注册', desc: '多数地区可以全程网办，拿到营业执照后再刻章、开对公账户。学生创业一般能享受费用减免。' },
  { title: '别忘了税务和记账', desc: '登记后要按期申报，即使没有收入也要零申报。业务不多时可以找代账，一年成本通常不高。' }
];
</script>

<style scoped>
.hero-btns {
  display: flex;
  gap: 12px;
  margin-top: 26px;
}

.hero-btn {
  border: none;
  color: var(--c-primary-deep);
  background: #fff;
}

.hero-btn--ghost {
  color: #fff;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.45);
}

.hero-btn--ghost:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.26);
}

.trait-card,
.reason-card,
.register-card {
  padding: 26px 24px;
}

.trait-icon {
  width: 46px;
  height: 46px;
  margin-bottom: 14px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  font-size: 23px;
  color: var(--c-primary);
  background: var(--c-soft);
}

.trait-card h3,
.reason-card h3 {
  margin: 0 0 8px;
  font-size: 17px;
}

.trait-card p,
.reason-card p,
.register-card p {
  margin: 0;
  line-height: 1.85;
  color: var(--portal-text-2);
}

.register-card b {
  display: block;
  margin-bottom: 8px;
  font-size: 16px;
}

.note {
  margin: 22px 0 0;
  font-size: 14px;
  line-height: 1.8;
}

.route {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  gap: 18px;
}

.route > li {
  position: relative;
  display: flex;
  gap: 20px;
  padding: 24px 26px;
  background: var(--portal-card);
  border: 1px solid var(--portal-border);
  border-radius: var(--portal-radius);
}

.route-step {
  flex-shrink: 0;
  width: 52px;
  height: 52px;
  display: grid;
  place-items: center;
  border-radius: 16px;
  font-size: 22px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, var(--c-primary), var(--c-mint));
}

.route-body h3 {
  margin: 0 0 6px;
  font-size: 18px;
}

.route-body > p {
  margin: 0 0 10px;
  line-height: 1.8;
  color: var(--portal-text-2);
}

.route-body ul {
  margin: 0 0 10px;
  padding-left: 18px;
  font-size: 14px;
  line-height: 1.9;
  color: var(--portal-text-2);
}

.route-line {
  position: absolute;
  left: 52px;
  bottom: -18px;
  width: 1px;
  height: 18px;
  background: var(--portal-border);
}

.apply-band {
  padding: 46px 0;
  color: #fff;
  background: linear-gradient(120deg, var(--c-primary-dark), var(--c-primary-deep) 55%, var(--c-mint) 130%);
}

.apply-band-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 28px;
}

.apply-band h2 {
  margin: 0 0 8px;
  font-size: 24px;
}

.apply-band p {
  margin: 0;
  color: rgba(255, 255, 255, 0.82);
}

.apply-band-btn {
  flex-shrink: 0;
  border: none;
  font-weight: 600;
  color: var(--c-primary-deep);
  background: #fff;
}

@media (max-width: 860px) {
  .route > li {
    flex-direction: column;
    gap: 14px;
  }

  .route-line {
    display: none;
  }

  .apply-band-inner {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>

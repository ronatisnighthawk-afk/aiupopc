<template>
  <div class="about-page">
    <PageHero kicker="面向园区与地方政府" title="关于平台" :desc="site.description">
      <div class="hero-btns">
        <el-button size="large" class="hero-btn" @click="router.push('/cooperation?type=8')">预约演示</el-button>
        <el-button size="large" class="hero-btn hero-btn--ghost" @click="scrollTo('match')">对照认定要求</el-button>
      </div>
    </PageHero>

    <section class="section">
      <div class="container about-intro">
        <div class="about-card">
          <img :src="logo" :alt="site.name" />
          <b>{{ site.name }}</b>
          <span>{{ site.nameLines[1] }}</span>
        </div>
        <div class="about-text">
          <SectionTitle seal="定" title="让 OPC 社区从“建起来”到“跑起来”" />
          <p>
            越来越多的园区和地方开始建设 OPC（One Person Company，一人公司）社区：场地有了、政策有了，
            难的是持续有人来、来了有活干、资源用得上、成效看得见。
          </p>
          <p>
            {{ site.name }}把招商入驻、产业供需、AI 能力供给、券补资金管理、企业服务和运营监测装进一个平台：
            创业者一个入口办成事，运营方一套后台管起来，主管部门一块大屏看得清。
          </p>
          <div class="intro-stats">
            <div v-for="item in statItems" :key="item.label">
              <b>{{ item.value }}</b>
              <span>{{ item.label }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <SectionTitle seal="构" title="总体架构" desc="一个门户、一套运营后台、一个驾驶舱，底座是统一的 AI 能力中台" center />
        <div class="arch">
          <div v-for="layer in layers" :key="layer.name" class="arch-layer" :class="`arch-layer--${layer.tone}`">
            <span class="arch-name">{{ layer.name }}</span>
            <div class="arch-items">
              <span v-for="item in layer.items" :key="item">{{ item }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <SectionTitle seal="能" title="六大能力" center />
        <div class="grid grid-3">
          <div v-for="item in site.capabilities" :key="item.title" class="card cap-card">
            <span class="cap-icon"><XaIcon :name="item.icon" /></span>
            <div>
              <h3>{{ item.title }}</h3>
              <p>{{ item.desc }}</p>
            </div>
          </div>
        </div>
        <div class="card cockpit">
          <div class="cockpit-text">
            <h3>运营监测驾驶舱看什么</h3>
            <p>所有指标来自平台业务数据实时汇总，可按月、按季度导出，直接用于考核与验收材料。</p>
          </div>
          <div class="cockpit-metrics">
            <span v-for="metric in cockpitMetrics" :key="metric">{{ metric }}</span>
          </div>
        </div>
      </div>
    </section>

    <section id="match" class="section section--white">
      <div class="container">
        <SectionTitle
          seal="对"
          title="对照 OPC 孵化社区常见认定要求"
          desc="各地认定口径不同，以主管部门正式通知为准；下表为常见要求与平台能力的对应关系"
          center
        />
        <div class="match-table">
          <div class="match-row match-row--head">
            <span>常见要求</span>
            <span>要点</span>
            <span>平台对应能力</span>
          </div>
          <div v-for="row in matchRows" :key="row.need" class="match-row">
            <b>{{ row.need }}</b>
            <span>{{ row.points }}</span>
            <span class="match-cap">
              <i v-for="cap in row.caps" :key="cap">{{ cap }}</i>
            </span>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <SectionTitle seal="值" title="各方价值" center />
        <div class="grid grid-4">
          <div v-for="item in values" :key="item.who" class="card value-card">
            <span class="value-who">{{ item.who }}</span>
            <ul>
              <li v-for="point in item.points" :key="point">{{ point }}</li>
            </ul>
          </div>
        </div>
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <SectionTitle seal="交" title="部署与交付" desc="标准版最快 2 周上线，品牌、域名、栏目按园区定制" center />
        <div class="grid grid-4">
          <div v-for="item in delivery" :key="item.title" class="card deliver-card">
            <h3>{{ item.title }}</h3>
            <p>{{ item.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <SectionTitle seal="问" title="常见问题" center />
        <el-collapse class="faq">
          <el-collapse-item v-for="item in faqs" :key="item.q" :title="item.q" :name="item.q">
            <p>{{ item.a }}</p>
          </el-collapse-item>
        </el-collapse>
      </div>
    </section>

    <section class="section section--white">
      <div class="container contact-band card">
        <div>
          <h2>想在自己的园区落地一个 OPC 社区？</h2>
          <p>预约一次演示，我们按你的园区情况讲清楚建设路径、运营方式和投入产出。</p>
        </div>
        <div class="contact-actions">
          <el-button type="primary" size="large" @click="router.push('/cooperation?type=8')">预约演示</el-button>
          <el-button size="large" @click="router.push('/settle')">我是创业者，去入驻</el-button>
        </div>
      </div>
      <div v-if="hasContact" class="container contact-lines">
        <p v-if="site.contact.email"><XaIcon name="mail" />{{ site.contact.email }}</p>
        <p v-if="site.contact.phone"><XaIcon name="phone" />{{ site.contact.phone }}</p>
        <p v-if="site.contact.address"><XaIcon name="location" />{{ site.contact.address }}</p>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { getOpenStats, type PublicStats } from '@/api/portal';
import logo from '@/assets/logo.svg';
import PageHero from '@/components/PageHero.vue';
import SectionTitle from '@/components/SectionTitle.vue';
import XaIcon from '@/components/XaIcon.vue';
import { site } from '@/config/site';

const router = useRouter();
const stats = ref<PublicStats | null>(null);

const statItems = computed(() => {
  const s = stats.value;
  const show = (value?: number) => (s ? (value ?? 0).toLocaleString() : '—');
  return [
    { label: '入驻 OPC', value: show(s?.settledCount) },
    { label: '在架需求', value: show(s?.demandCount) },
    { label: '可用模型', value: show(s?.modelCount) },
    { label: '智能体', value: show(s?.agentCount) }
  ];
});

const layers = [
  { name: '服务对象', tone: 'user', items: ['OPC 创业者', '园区企业 / 产业方', '服务机构', '社区运营方', '主管部门'] },
  { name: '应用层', tone: 'app', items: ['综合服务门户', '供需大厅', '服务大厅', '活动培训', '社区经营管理', '运营监测驾驶舱'] },
  { name: 'AI 能力中台', tone: 'ai', items: ['Token 聚合与计费', '模型广场', '算力超市', '智能体广场', 'AIGC 创作', '算力券 / 模型券'] },
  { name: '基础设施', tone: 'base', items: ['公有云 SaaS', '私有化部署', '国产算力适配', '统一身份与权限', '数据安全与审计'] }
];

const cockpitMetrics = [
  '入驻主体数与增长',
  '需求发布与撮合成交',
  '订单交付与验收',
  'Token / 算力消耗',
  '券发放、核销与对账',
  '服务申请与办结率',
  '活动培训参与人次',
  '产业方向分布'
];

const matchRows = [
  {
    need: '专业服务',
    points: '普惠算力、模型调用、AI 工具栈与 API 接口支撑',
    caps: ['Token 超市', '模型广场', '算力超市', '智能体广场', 'AIGC 创作']
  },
  {
    need: '场地设施',
    points: '办公空间、集体注册、设施共享与入驻管理',
    caps: ['线下工位 / 集群注册入驻', '入驻审核与主体台账', '空间工位服务']
  },
  {
    need: '公共服务',
    points: '登记注册、财务代账、税务申报、法律咨询、知识产权',
    caps: ['服务大厅', '服务商派单与评价', '政策申报辅导']
  },
  {
    need: '产业对接',
    points: '真实订单引入、产业场景开放、人才对接',
    caps: ['供需大厅', '承接报名与履约留痕', '人才招聘']
  },
  {
    need: '培训活动',
    points: '技能实训、对接会、创业赛事常态化开展',
    caps: ['活动培训', 'OPC 成长训练营', '活动报名']
  },
  {
    need: '运营成效',
    points: '入驻规模、资源使用、政策兑现与产业成效可统计、可考核',
    caps: ['运营监测驾驶舱', '券补对账报表', '成果案例']
  }
];

const values = [
  { who: '主管部门', points: ['政策资金去向可追溯', '运营成效有数据、可考核', '产业培育情况一屏可见'] },
  { who: '园区运营方', points: ['招商入驻线上化', '服务与订单标准化管理', '运营人力成本降低'] },
  { who: 'OPC 创业者', points: ['算力、模型低成本可用', '订单送上门', '非核心事务交给服务商'] },
  { who: '企业与产业方', points: ['低成本找到 AI 服务', '需求快速撮合', '交付过程可追踪'] }
];

const delivery = [
  { title: 'SaaS 开通', desc: '在线开通独立站点，绑定园区域名与品牌，最快当周可用。' },
  { title: '私有化部署', desc: '部署到园区或政务云，数据完全自主，支持国产化环境。' },
  { title: '品牌与栏目定制', desc: 'Logo、配色、栏目、政策与服务目录按园区情况配置。' },
  { title: '运营陪跑', desc: '提供运营方案、内容与活动支持，帮助社区度过冷启动。' }
];

const faqs = [
  { q: '平台数据归谁所有？', a: '数据归园区（建设方）所有。私有化部署时全部数据存放在园区指定的环境中，平台方不留存。' },
  { q: '能和已有的政务或园区系统对接吗？', a: '可以。平台提供开放接口，可对接统一身份认证、政务服务平台、园区管理系统等，按项目评估对接方式。' },
  { q: '算力券、模型券的资金怎么管？', a: '券按批次设置额度、有效期与适用范围，发放、抵扣、核销全程记录，按月生成对账报表，资金使用可追溯。' },
  { q: '上线需要多长时间？', a: '标准版最快 2 周完成部署、品牌配置与内容初始化；涉及系统对接或深度定制的，按项目排期。' },
  { q: '运营方需要配多少人？', a: '平台把审核、派单、统计等流程线上化，常规规模的社区 1—2 名运营人员即可维持日常运营。' }
];

const hasContact = computed(() => !!(site.contact.email || site.contact.phone || site.contact.address));

const scrollTo = (id: string) => document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' });

onMounted(async () => {
  const res = await getOpenStats().catch(() => null);
  stats.value = res?.data || null;
});
</script>

<style scoped>
.hero-btns {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 26px;
}

.hero-btn {
  border: none;
  font-weight: 600;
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

.about-intro {
  display: grid;
  grid-template-columns: 300px 1fr;
  gap: 48px;
  align-items: center;
}

.about-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding: 36px 24px;
  text-align: center;
  border-radius: 20px;
  background: #fff;
  border: 1px solid var(--portal-border);
  box-shadow: var(--portal-shadow);
}

.about-card img {
  width: 120px;
  height: 120px;
}

.about-card b {
  font-family: var(--portal-display);
  font-size: 22px;
}

.about-card span {
  font-size: 14px;
  color: var(--c-primary);
}

.about-text p {
  margin: 0 0 14px;
  font-size: 15px;
  line-height: 1.95;
  color: var(--portal-text-2);
}

.intro-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-top: 22px;
}

.intro-stats div {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px 16px;
  border-radius: 12px;
  background: var(--c-soft);
}

.intro-stats b {
  font-family: var(--portal-display);
  font-size: 26px;
  color: var(--c-primary-deep);
}

.intro-stats span {
  font-size: 13px;
  color: var(--portal-text-3);
}

.arch {
  display: grid;
  gap: 12px;
}

.arch-layer {
  display: grid;
  grid-template-columns: 140px 1fr;
  align-items: stretch;
  overflow: hidden;
  border-radius: 14px;
  border: 1px solid var(--portal-border);
  background: #fff;
}

.arch-name {
  display: grid;
  place-items: center;
  padding: 14px;
  font-weight: 700;
  color: #fff;
}

.arch-layer--user .arch-name {
  background: #5b6b8c;
}

.arch-layer--app .arch-name {
  background: var(--c-primary);
}

.arch-layer--ai .arch-name {
  background: linear-gradient(135deg, var(--c-primary-deep), var(--c-mint));
}

.arch-layer--base .arch-name {
  background: var(--c-primary-dark);
}

.arch-items {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding: 14px 18px;
}

.arch-items span {
  padding: 8px 14px;
  border-radius: 8px;
  font-size: 14px;
  background: var(--c-soft);
  border: 1px solid #e1e9f8;
}

.arch-layer--ai .arch-items span {
  background: #e9f7f3;
  border-color: #cdeee5;
}

.cap-card {
  display: flex;
  gap: 16px;
  padding: 22px;
}

.cap-icon {
  width: 46px;
  height: 46px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 14px;
  font-size: 23px;
  color: var(--c-primary-deep);
  background: #eaf1ff;
}

.cap-card h3 {
  margin: 0 0 6px;
  font-size: 17px;
}

.cap-card p {
  margin: 0;
  font-size: 14px;
  line-height: 1.75;
  color: var(--portal-text-2);
}

.cockpit {
  display: grid;
  grid-template-columns: 300px 1fr;
  gap: 28px;
  align-items: center;
  margin-top: 20px;
  padding: 26px 28px;
  color: #fff;
  border: none;
  background: linear-gradient(120deg, #0b1a3d, #12306f 55%, #0f5c63);
}

.cockpit h3 {
  margin: 0 0 8px;
  font-size: 20px;
}

.cockpit p {
  margin: 0;
  font-size: 14px;
  line-height: 1.75;
  color: rgba(255, 255, 255, 0.75);
}

.cockpit-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

.cockpit-metrics span {
  padding: 12px;
  border-radius: 10px;
  font-size: 14px;
  text-align: center;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(143, 227, 209, 0.25);
}

.match-table {
  overflow: hidden;
  border-radius: 14px;
  border: 1px solid var(--portal-border);
}

.match-row {
  display: grid;
  grid-template-columns: 140px 1.1fr 1.6fr;
  gap: 16px;
  align-items: center;
  padding: 16px 20px;
  font-size: 14px;
  background: #fff;
}

.match-row + .match-row {
  border-top: 1px solid var(--portal-border);
}

.match-row--head {
  font-weight: 700;
  color: #fff;
  background: var(--c-primary-deep);
}

.match-row b {
  font-size: 15px;
}

.match-cap {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.match-cap i {
  padding: 3px 10px;
  border-radius: 999px;
  font-style: normal;
  font-size: 13px;
  color: var(--c-mint-deep);
  background: #e6f7f3;
}

.value-card {
  padding: 22px;
}

.value-who {
  display: inline-block;
  margin-bottom: 10px;
  padding: 4px 12px;
  border-radius: 8px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, var(--c-primary-deep), var(--c-mint));
}

.value-card ul {
  margin: 0;
  padding-left: 18px;
  line-height: 2;
  color: var(--portal-text-2);
}

.deliver-card {
  padding: 22px;
}

.deliver-card h3 {
  margin: 0 0 8px;
  font-size: 17px;
}

.deliver-card p {
  margin: 0;
  font-size: 14px;
  line-height: 1.75;
  color: var(--portal-text-2);
}

.faq {
  max-width: 900px;
  margin: 0 auto;
  border-radius: var(--portal-radius);
  overflow: hidden;
  background: #fff;
}

.faq :deep(.el-collapse-item__header) {
  padding: 0 20px;
  font-size: 15px;
}

.faq :deep(.el-collapse-item__content) {
  padding: 0 20px 16px;
}

.faq p {
  margin: 0;
  line-height: 1.8;
  color: var(--portal-text-2);
}

.contact-band {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 30px 34px;
  background: linear-gradient(120deg, var(--c-soft), #fff 70%);
}

.contact-band h2 {
  margin: 0 0 8px;
  font-size: 24px;
}

.contact-band p {
  margin: 0;
  color: var(--portal-text-2);
}

.contact-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  flex-shrink: 0;
}

.contact-lines {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 28px;
  margin-top: 16px;
  color: var(--portal-text-2);
}

.contact-lines p {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin: 0;
}

@media (max-width: 960px) {
  .about-intro,
  .cockpit {
    grid-template-columns: minmax(0, 1fr);
  }

  .about-card {
    max-width: 320px;
  }

  .cockpit-metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .match-row {
    grid-template-columns: minmax(0, 1fr);
    gap: 6px;
  }

  .match-row--head {
    display: none;
  }

  .contact-band {
    flex-direction: column;
    align-items: flex-start;
  }
}

@media (max-width: 640px) {
  .arch-layer {
    grid-template-columns: minmax(0, 1fr);
  }

  .intro-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>

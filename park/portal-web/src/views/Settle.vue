<template>
  <div class="settle-page">
    <PageHero
      kicker="入驻即享 · 政策 + 资源 + 订单 + 服务"
      title="OPC 入驻"
      desc="面向 AI 驱动的一人公司、超级个体与 10 人以下微型团队。线下工位、集群注册两种方式入驻，审核通过即开通算力券、模型券与承接需求资格。"
    >
      <div class="hero-btns">
        <el-button size="large" class="hero-btn" @click="openApply">立即申请入驻</el-button>
        <el-button size="large" class="hero-btn hero-btn--ghost" @click="scrollTo('flow')">了解入驻流程</el-button>
      </div>
    </PageHero>

    <div v-if="mine" class="container">
      <div class="card status-card">
        <div class="status-main">
          <span class="status-label">我的入驻申请</span>
          <b>{{ mine.companyName || mine.projectName }}</b>
          <el-tag :type="settleStatuses[mine.status]?.type || 'info'" effect="light">
            {{ settleStatuses[mine.status]?.label || '未知' }}
          </el-tag>
          <span class="muted">{{ formatDate(mine.createTime) }} 提交</span>
        </div>
        <p v-if="mine.status === '1'" class="status-tip">已入驻，可以在供需大厅承接需求，算力券与模型券在个人中心查看。</p>
        <p v-else-if="mine.status === '0'" class="status-tip">运营方正在审核，1—3 个工作日内会有结果。</p>
        <p v-else-if="mine.status === '2'" class="status-tip">未通过：{{ mine.auditRemark || '请按审核意见补充后重新提交' }}</p>
        <div class="status-actions">
          <el-button v-if="mine.status === '1'" type="primary" @click="router.push('/market')">去供需大厅接单</el-button>
          <el-button v-if="mine.status === '2' || mine.status === '3'" type="primary" @click="applyVisible = true">重新申请</el-button>
          <el-button @click="router.push('/user?tab=settle')">在个人中心查看</el-button>
        </div>
      </div>
    </div>

    <section class="section">
      <div class="container">
        <SectionTitle seal="解" title="什么是 OPC" desc="One Person Company：一个人或微型团队，借助 AI 完成一家公司的全流程" />
        <div class="grid grid-3">
          <div v-for="item in traits" :key="item.title" class="card trait-card">
            <span class="trait-icon"><XaIcon :name="item.icon" /></span>
            <h3>{{ item.title }}</h3>
            <p>{{ item.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <SectionTitle seal="谁" title="入驻对象" desc="主营方向与 AI 相关、团队一般不超过 10 人，遵守法律法规与数据安全要求" />
        <div class="grid grid-4">
          <div v-for="item in opcEntityTypes" :key="item.value" class="card who-card">
            <XaIcon name="check" class="who-check" />
            <span>{{ item.label }}</span>
          </div>
        </div>
        <div class="industries">
          <span class="muted">重点产业方向：</span>
          <span v-for="item in opcIndustries.filter(i => i.value !== '9')" :key="item.value" class="chip">{{ item.label }}</span>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <SectionTitle seal="享" title="入驻权益" desc="政策、资源、订单、服务四位一体" />
        <div class="grid grid-3">
          <div v-for="item in site.benefits" :key="item.title" class="card benefit-card">
            <span class="trait-icon"><XaIcon :name="item.icon" /></span>
            <div>
              <h3>{{ item.title }}</h3>
              <p>{{ item.desc }}</p>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <SectionTitle seal="式" title="两种入驻形式" />
        <div class="grid grid-2">
          <div v-for="item in settleModes" :key="item.title" class="card mode-card">
            <h3>{{ item.title }}</h3>
            <p>{{ item.desc }}</p>
            <ul>
              <li v-for="point in item.points" :key="point">{{ point }}</li>
            </ul>
          </div>
        </div>
      </div>
    </section>

    <section id="flow" class="section">
      <div class="container">
        <SectionTitle seal="流" title="入驻流程" desc="材料齐全最快 3—5 个工作日完成入驻与注册" center />
        <ol class="flow">
          <li v-for="(step, index) in site.settleSteps" :key="step.title">
            <span class="flow-no">{{ index + 1 }}</span>
            <b>{{ step.title }}</b>
            <p>{{ step.desc }}</p>
          </li>
        </ol>
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <SectionTitle seal="办" title="开办指南" desc="通用流程供参考，各地要求以当地市场监管与税务部门口径为准；可在服务大厅申请代办" />
        <div class="grid grid-2">
          <div v-for="item in registerSteps" :key="item.title" class="card register-card">
            <b>{{ item.title }}</b>
            <p>{{ item.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <SectionTitle seal="问" title="常见问题" />
        <el-collapse class="faq">
          <el-collapse-item v-for="item in faqs" :key="item.q" :title="item.q" :name="item.q">
            <p>{{ item.a }}</p>
          </el-collapse-item>
        </el-collapse>
      </div>
    </section>

    <section class="apply-band">
      <div class="container apply-band-inner">
        <div>
          <h2>准备好了？现在就申请入驻</h2>
          <p>在线填写主体与项目信息，审核通过后开通全部入驻权益。</p>
        </div>
        <el-button size="large" class="apply-band-btn" @click="openApply">立即申请入驻</el-button>
      </div>
    </section>

    <OpcApplyDialog v-model="applyVisible" @submitted="loadMine" />
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus';
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { getMySettle, type OpcApplyItem } from '@/api/portal';
import OpcApplyDialog from '@/components/OpcApplyDialog.vue';
import PageHero from '@/components/PageHero.vue';
import SectionTitle from '@/components/SectionTitle.vue';
import XaIcon from '@/components/XaIcon.vue';
import { useLoginGate } from '@/composables/useLoginGate';
import { site } from '@/config/site';
import { opcEntityTypes, opcIndustries } from '@/constants/dicts';
import { isLoggedIn } from '@/store/user';
import { formatDate } from '@/utils/format';

const router = useRouter();
const requireLogin = useLoginGate();
const applyVisible = ref(false);
const mine = ref<OpcApplyItem | null>(null);

const settleStatuses: Record<string, { label: string; type: 'warning' | 'success' | 'danger' | 'info' }> = {
  '0': { label: '审核中', type: 'warning' },
  '1': { label: '已入驻', type: 'success' },
  '2': { label: '未通过', type: 'danger' },
  '3': { label: '已撤回', type: 'info' }
};

const loadMine = async () => {
  if (!isLoggedIn()) {
    return;
  }
  const res = await getMySettle().catch(() => null);
  mine.value = res?.data || null;
};

const openApply = () => {
  if (!requireLogin('请先登录后再申请入驻')) {
    return;
  }
  if (mine.value?.status === '0') {
    ElMessage.info('你的入驻申请正在审核中，请耐心等待');
    return;
  }
  if (mine.value?.status === '1') {
    ElMessage.success('你已入驻社区，无需重复申请');
    return;
  }
  applyVisible.value = true;
};

const scrollTo = (id: string) => document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' });

const traits = [
  { icon: 'users', title: '一个人就是一家公司', desc: '策划、研发、交付、运营由个人或微型团队完成，大模型、智能体把重复劳动接过去。' },
  { icon: 'money', title: '轻资产、低成本启动', desc: '一台电脑加 AI 工具链即可开工，不囤货、不租大办公室、不先招人。' },
  { icon: 'link', title: '以订单和交付立身', desc: '靠真实订单和交付质量积累口碑，社区负责把需求和资源送到门口。' }
];

const settleModes = [
  {
    title: '线下工位入驻',
    desc: '在社区空间拎包办公，适合需要协作、路演和线下对接的团队。',
    points: ['开放工位 / 独立工位按需选择', '会议室、路演厅、AIGC 工作站共享', '优先参加线下对接会与实训']
  },
  {
    title: '集群注册入驻',
    desc: '不需要到场办公，使用社区提供的注册地址完成登记，线上享受服务。',
    points: ['支持“一址多照”集群注册', '代办登记、刻章、开户与税务报到', '线上承接需求、领取算力券与模型券']
  }
];

const registerSteps = [
  { title: '选择主体类型', desc: '常见为个体工商户和一人有限责任公司：前者手续简单、成本低；后者更规范，适合签合同、开发票的业务。' },
  { title: '准备名称与经营范围', desc: '核名前多备几个名称，经营范围按实际业务填写，例如软件开发、设计服务、广告制作、技术服务等。' },
  { title: '办理登记注册', desc: '多数地区可全程网办；使用社区集群注册地址的，由社区协助出具场地证明，拿到执照后刻章、开户。' },
  { title: '税务报到与记账', desc: '登记后需按期申报，无收入也要零申报。业务量不大时可在服务大厅申请代账服务。' }
];

const faqs = [
  { q: '还没注册公司可以入驻吗？', a: '可以。主体类型选择「自然人创业者（拟注册）」，入驻后可以在服务大厅申请注册代办。' },
  { q: '入驻需要收费吗？', a: '入驻申请与平台基础服务不收费；工位、代账等服务按园区政策和服务商报价执行，政策范围内可用补贴抵扣。' },
  { q: '算力券、模型券怎么用？', a: '审核通过后按政策额度发放到你的账户，在 Token 超市调用模型、在算力超市申领算力时自动抵扣，用量明细随时可查。' },
  { q: '没有订单怎么办？', a: '供需大厅持续发布园区企业与产业方的需求，入驻 OPC 可以直接报名承接；运营方也会按赛道定向推荐。' }
];

onMounted(loadMine);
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

.status-card {
  position: relative;
  margin-top: -40px;
  padding: 20px 24px;
  box-shadow: var(--portal-shadow);
}

.status-main {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
}

.status-label {
  font-size: 13px;
  color: var(--portal-text-3);
}

.status-main b {
  font-size: 18px;
}

.status-tip {
  margin: 10px 0 14px;
  color: var(--portal-text-2);
}

.status-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.trait-card,
.register-card,
.mode-card {
  padding: 26px 24px;
}

.trait-icon {
  width: 46px;
  height: 46px;
  margin-bottom: 14px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 14px;
  font-size: 23px;
  color: var(--c-primary-deep);
  background: #eaf1ff;
}

.trait-card h3,
.benefit-card h3,
.mode-card h3 {
  margin: 0 0 8px;
  font-size: 17px;
}

.trait-card p,
.benefit-card p,
.register-card p,
.mode-card p {
  margin: 0;
  line-height: 1.8;
  color: var(--portal-text-2);
}

.who-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 20px 22px;
  font-size: 15px;
  font-weight: 600;
}

.who-check {
  font-size: 20px;
  color: var(--c-mint);
}

.industries {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-top: 20px;
}

.industries .chip {
  cursor: default;
}

.benefit-card {
  display: flex;
  gap: 16px;
  padding: 22px;
}

.benefit-card .trait-icon {
  margin-bottom: 0;
  color: var(--c-mint-deep);
  background: #e6f7f3;
}

.mode-card ul {
  margin: 12px 0 0;
  padding-left: 18px;
  line-height: 2;
  color: var(--portal-text-2);
}

.register-card b {
  display: block;
  margin-bottom: 8px;
  font-size: 16px;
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
  padding: 22px;
  border-radius: var(--portal-radius);
  background: #fff;
  border: 1px solid var(--portal-border);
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

.faq {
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
  .flow {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .apply-band-inner {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>

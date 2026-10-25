<template>
  <div>
    <section class="hero">
      <div class="container hero-inner">
        <div class="hero-text">
          <span class="hero-kicker">AI 办公 · 模型 API · AIGC 创作</span>
          <h1>让团队真正用上 AI</h1>
          <p class="hero-lead">
            办公智能体帮你选型、试用、开通和培训；大模型 API 一个令牌调用国产主流模型；AIGC 创作台做视频与图片。按量计费，企业可对公采购。
          </p>
          <div class="hero-actions">
            <el-button type="primary" size="large" @click="router.push('/office')">浏览 AI 办公</el-button>
            <el-button size="large" @click="goKey">获取 API Key</el-button>
          </div>
          <div class="hero-stats">
            <span><b>{{ products.length || '-' }}</b> 款 AI 办公产品</span>
            <span><b>{{ models.length || '-' }}</b> 个可调用模型</span>
            <span><b>{{ vendors.length || '-' }}</b> 家模型厂商</span>
          </div>
        </div>
        <div class="hero-panel card">
          <div class="panel-head">一个令牌，调用全部模型</div>
          <pre class="panel-code">{{ snippet }}</pre>
          <div class="panel-vendors">
            <span v-for="vendor in vendors.slice(0, 6)" :key="vendor" class="mini-tag">{{ vendor }}</span>
          </div>
        </div>
      </div>
    </section>

    <section class="container pillars">
      <router-link to="/office" class="card pillar">
        <span class="pillar-kicker">AI 办公</span>
        <h2>办公智能体选型与落地</h2>
        <p>写文档、做表格、整理资料、电商运营交给 AI。协助申请试用、开通企业版，并安排上手培训。</p>
        <div class="pillar-tags">
          <span v-for="item in products.slice(0, 4)" :key="item.productId" class="mini-tag">{{ item.name }}</span>
        </div>
        <span class="pillar-more">查看全部产品 →</span>
      </router-link>
      <router-link to="/models" class="card pillar">
        <span class="pillar-kicker">模型 API</span>
        <h2>国产大模型统一接入</h2>
        <p>兼容 OpenAI 接口，替换接口地址和令牌即可调用；按量计费，用量明细随时可查，企业可对公采购。</p>
        <div class="pillar-tags">
          <span v-for="vendor in vendors.slice(0, 4)" :key="vendor" class="mini-tag">{{ vendor }}</span>
        </div>
        <span class="pillar-more">查看模型与接入方式 →</span>
      </router-link>
      <router-link v-if="site.studioUrl" to="/sso?target=studio" class="card pillar">
        <span class="pillar-kicker">AIGC 创作</span>
        <h2>视频与图片创作台</h2>
        <p>文生视频、图生视频、首尾帧、全能参考与分镜成片，用同一个账号和余额；生成内容按规定带「AI 生成」标识。</p>
        <div class="pillar-tags">
          <span v-for="tag in studioTags" :key="tag" class="mini-tag">{{ tag }}</span>
        </div>
        <span class="pillar-more">进入创作台 →</span>
      </router-link>
    </section>

    <section v-if="products.length" class="container block">
      <div class="block-head">
        <div>
          <h2>精选 AI 办公产品</h2>
          <p class="muted">登录后可直接申请试用或提交采购咨询</p>
        </div>
        <router-link to="/office" class="more-link">全部产品 →</router-link>
      </div>
      <div class="grid grid-3">
        <OfficeCard v-for="item in products.slice(0, 3)" :key="item.productId" :product="item" @lead="openLead" />
      </div>
    </section>

    <section v-if="pricedModels.length" class="container block">
      <div class="block-head">
        <div>
          <h2>模型与价格</h2>
          <p class="muted">单位：元 / 百万 Tokens；分档计价的模型显示最低档价格</p>
        </div>
        <router-link to="/models" class="more-link">全部模型 →</router-link>
      </div>
      <div class="card model-table">
        <div class="model-row model-row--head">
          <span>模型</span>
          <span>厂商</span>
          <span>输入</span>
          <span>输出</span>
        </div>
        <div v-for="item in pricedModels" :key="item.modelId" class="model-row">
          <span class="model-name">{{ item.displayName || item.modelName }}</span>
          <span class="muted">{{ item.vendor || '-' }}</span>
          <span>{{ formatPrice(item.inputPrice) }}</span>
          <span>{{ item.outputPrice != null ? formatPrice(item.outputPrice) : '-' }}</span>
        </div>
      </div>
    </section>

    <section class="container block">
      <h2 class="center-title">为什么选择我们</h2>
      <div class="grid grid-4">
        <div v-for="item in reasons" :key="item.title" class="card reason">
          <XaIcon :name="item.icon" />
          <b>{{ item.title }}</b>
          <p>{{ item.desc }}</p>
        </div>
      </div>
    </section>

    <section class="container block">
      <h2 class="center-title">四步开始使用</h2>
      <div class="steps">
        <div v-for="(step, index) in steps" :key="step.title" class="step">
          <span class="step-no">{{ index + 1 }}</span>
          <b>{{ step.title }}</b>
          <p>{{ step.desc }}</p>
        </div>
      </div>
    </section>

    <section class="container block">
      <div class="block-head">
        <div>
          <h2>行业解决方案</h2>
          <p class="muted">面向园区与学校的 AI 社区平台，已集成 AI 办公与模型 API</p>
        </div>
      </div>
      <div class="grid grid-2">
        <a v-for="item in site.solutions" :key="item.url" :href="item.url" target="_blank" rel="noopener" class="card solution">
          <b>{{ item.title }} ↗</b>
          <p>{{ item.desc }}</p>
        </a>
      </div>
    </section>

    <section class="container">
      <div class="cta">
        <div>
          <h2>企业采购、渠道合作</h2>
          <p>团队批量开通 AI 办公、Token 对公采购、成为推广伙伴，都可以先留个需求。</p>
        </div>
        <el-button type="primary" size="large" @click="router.push('/contact')">提交需求</el-button>
      </div>
    </section>

    <OfficeLeadDialog v-model="leadVisible" :product="leadTarget" :lead-type="leadType" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { listOfficeProducts, type OfficeProduct } from '@/api/office';
import { listModels, type ModelItem } from '@/api/portal';
import OfficeCard from '@/components/OfficeCard.vue';
import OfficeLeadDialog from '@/components/OfficeLeadDialog.vue';
import XaIcon from '@/components/XaIcon.vue';
import { useOfficeLead } from '@/composables/useOfficeLead';
import { site } from '@/config/site';
import { isLoggedIn } from '@/store/user';
import { formatPrice } from '@/utils/format';

const router = useRouter();
const studioTags = ['Seedance 视频', '分镜成片', '灵感广场'];
const products = ref<OfficeProduct[]>([]);
const models = ref<ModelItem[]>([]);
const { leadVisible, leadTarget, leadType, openLead } = useOfficeLead();

const vendors = computed(() => [...new Set(models.value.map(item => item.vendor).filter(Boolean))]);
/** 首页只放有单价的文本与多模态模型，推荐的排前面 */
const pricedModels = computed(() =>
  models.value
    .filter(item => item.inputPrice != null && ['1', '2'].includes(item.modelType))
    .sort((a, b) => Number(b.isRecommend === 'Y') - Number(a.isRecommend === 'Y'))
    .slice(0, 6)
);

const snippet = [
  'from openai import OpenAI',
  '',
  `client = OpenAI(base_url="${site.apiBaseUrl}",`,
  '                api_key="sk-你的令牌")',
  'client.chat.completions.create(',
  '    model="qwen3.8-flash",',
  '    messages=[{"role": "user", "content": "写一份周报"}])'
].join('\n');

const reasons = [
  { icon: 'help', title: '选型与培训', desc: '按团队规模和场景推荐产品，开通后安排上手培训与场景陪跑。' },
  { icon: 'shield', title: '国产合规模型', desc: '接入国内已备案的主流大模型，数据在境内处理，不用请求内容训练模型。' },
  { icon: 'users', title: '一个账号全打通', desc: 'AI 办公咨询、API 令牌与用量都在同一个账号里管理。' },
  { icon: 'money', title: '企业对公采购', desc: '支持企业对公采购与批量开通，按需定制额度。' }
];

const steps = [
  { title: '注册账号', desc: '手机号注册，一分钟完成' },
  { title: '选择产品或模型', desc: '浏览 AI 办公产品，或在模型 API 页挑选模型' },
  { title: '试用或获取令牌', desc: '申请办公产品试用；在个人中心获取 API 令牌' },
  { title: '落地使用', desc: '顾问协助开通与培训；替换接口地址即可调用模型' }
];

const goKey = () => {
  if (isLoggedIn()) {
    router.push({ path: '/user', query: { tab: 'dev' } });
  } else {
    router.push({ path: '/register', query: { redirect: '/user?tab=dev' } });
  }
};

onMounted(async () => {
  const [officeRes, modelRes] = await Promise.allSettled([listOfficeProducts(), listModels()]);
  if (officeRes.status === 'fulfilled') {
    products.value = officeRes.value.data || [];
  }
  if (modelRes.status === 'fulfilled') {
    models.value = modelRes.value.data || [];
  }
});
</script>

<style scoped>
.hero {
  padding: 56px 0 48px;
  background: linear-gradient(180deg, var(--primary-soft) 0%, var(--portal-bg) 100%);
  border-bottom: 1px solid var(--portal-border);
}

.hero-inner {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(0, 1fr);
  gap: 40px;
  align-items: center;
}

.hero-kicker {
  display: inline-block;
  margin-bottom: 12px;
  color: var(--brand-teal);
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.8px;
}

.hero h1 {
  margin: 0;
  font-size: 44px;
  line-height: 1.25;
  letter-spacing: -1px;
}

.hero-lead {
  margin: 18px 0 0;
  font-size: 17px;
  line-height: 1.8;
  color: var(--portal-text-2);
  max-width: 600px;
}

.hero-actions {
  margin-top: 28px;
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.hero-actions .el-button + .el-button {
  margin-left: 0;
}

.hero-stats {
  margin-top: 28px;
  display: flex;
  flex-wrap: wrap;
  gap: 10px 28px;
  font-size: 14px;
  color: var(--portal-text-2);
}

.hero-stats b {
  font-size: 22px;
  color: var(--portal-text);
  margin-right: 4px;
}

.hero-panel {
  padding: 22px;
  box-shadow: var(--portal-shadow);
}

.panel-head {
  font-weight: 600;
  margin-bottom: 12px;
}

.panel-code {
  margin: 0;
  padding: 16px;
  border-radius: 8px;
  background: #13212e;
  color: #d6e4f0;
  font-family: var(--portal-mono);
  font-size: 13px;
  line-height: 1.7;
  overflow-x: auto;
  white-space: pre;
}

.panel-vendors {
  margin-top: 14px;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.pillars {
  margin-top: 40px;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
}

.pillar {
  padding: 28px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  color: var(--portal-text);
}

.pillar-kicker {
  color: var(--brand-teal);
  font-size: 13px;
  font-weight: 600;
}

.pillar h2 {
  margin: 0;
  font-size: 24px;
}

.pillar p {
  margin: 0;
  color: var(--portal-text-2);
  line-height: 1.8;
}

.pillar-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  min-height: 22px;
}

.pillar-more {
  margin-top: auto;
  color: var(--primary);
  font-size: 14px;
  font-weight: 500;
}

.block {
  margin-top: 56px;
}

.block-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
}

.block-head h2,
.center-title {
  margin: 0;
  font-size: 28px;
}

.block-head p {
  margin: 6px 0 0;
  font-size: 14px;
}

.center-title {
  text-align: center;
  margin-bottom: 24px;
}

.model-table {
  overflow: hidden;
}

.model-row {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(0, 1fr) minmax(0, 1fr) minmax(0, 1fr);
  gap: 12px;
  padding: 14px 20px;
  border-top: 1px solid var(--portal-border);
  font-size: 14px;
}

.model-row--head {
  border-top: none;
  background: var(--surface-subtle);
  font-weight: 600;
  color: var(--portal-text-2);
}

.model-name {
  font-family: var(--portal-mono);
  overflow-wrap: anywhere;
}

.reason {
  padding: 22px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.reason :deep(svg) {
  width: 26px;
  height: 26px;
  color: var(--primary);
}

.reason p {
  margin: 0;
  font-size: 14px;
  color: var(--portal-text-2);
  line-height: 1.7;
}

.steps {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.step {
  padding: 20px;
  border-radius: var(--portal-radius);
  background: var(--surface-subtle);
}

.step-no {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--primary);
  color: #fff;
  font-weight: 700;
  margin-bottom: 10px;
}

.step p {
  margin: 6px 0 0;
  font-size: 14px;
  color: var(--portal-text-2);
  line-height: 1.7;
}

.solution {
  padding: 24px;
  color: var(--portal-text);
}

.solution p {
  margin: 8px 0 0;
  color: var(--portal-text-2);
  line-height: 1.7;
}

.cta {
  margin-top: 56px;
  padding: 32px;
  border-radius: 14px;
  background: var(--nav-bg);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
}

.cta h2 {
  margin: 0;
  font-size: 24px;
}

.cta p {
  margin: 8px 0 0;
  color: rgba(255, 255, 255, 0.78);
}

@media (max-width: 900px) {
  .hero {
    padding: 32px 0;
  }

  .hero-inner,
  .pillars {
    grid-template-columns: minmax(0, 1fr);
  }

  .hero h1 {
    font-size: 32px;
  }

  .hero-lead {
    font-size: 15px;
  }

  .steps {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .block-head h2,
  .center-title {
    font-size: 22px;
  }

  .model-row {
    grid-template-columns: minmax(0, 1.6fr) minmax(0, 1fr) minmax(0, 0.8fr) minmax(0, 0.8fr);
    padding: 12px 14px;
    font-size: 13px;
  }

  .cta {
    padding: 24px;
  }
}
</style>

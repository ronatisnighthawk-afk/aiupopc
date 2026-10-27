<template>
  <div>
    <PageHero
      kicker="统一接口 · 按量计费 · 国产大模型"
      title="AIupOPC Token 超市"
      desc="一个账号、一个令牌，调用平台接入的全部大模型。兼容 OpenAI 接口规范，替换接口地址和令牌即可使用；按实际用量计费，用量明细随时可查。"
    />

    <div class="container api-page">
      <div class="card endpoint">
        <div class="endpoint-main">
          <span class="endpoint-label">接口地址（Base URL）</span>
          <code class="endpoint-url">{{ site.apiBaseUrl }}</code>
          <p class="endpoint-tip">给代码和工具用的地址，不是网页，浏览器直接打开会显示报错。复制后填进代码或 Cherry Studio 等工具里，<a href="#samples" @click.prevent="toSamples">看调用示例</a></p>
        </div>
        <div class="endpoint-actions">
          <el-button @click="copy(site.apiBaseUrl)">复制地址</el-button>
          <el-button type="primary" @click="goKey">获取 API Key</el-button>
          <a :href="site.tokenConsoleUrl" class="el-button el-button--primary is-plain">进入 Token 超市 ↗</a>
        </div>
      </div>

      <ol class="steps">
        <li v-for="(step, index) in steps" :key="step.title">
          <span class="step-no">{{ index + 1 }}</span>
          <div>
            <b>{{ step.title }}</b>
            <p>{{ step.desc }}</p>
          </div>
        </li>
      </ol>

      <section class="block">
        <div class="block-head">
          <h2>模型与价格</h2>
          <span class="muted">单位：元；分档计价的模型显示最低档价格，点卡片看详情和调用示例</span>
        </div>
        <ModelBrowser key-to="/user?tab=dev" />
      </section>

      <section id="samples" class="block">
        <h2>调用示例</h2>
        <div class="card code-card">
          <div class="code-tabs">
            <button
              v-for="item in samples"
              :key="item.key"
              type="button"
              :class="{ active: activeKey === item.key }"
              @click="activeKey = item.key"
            >
              {{ item.label }}
            </button>
            <el-button class="code-copy" size="small" @click="copy(currentSample)">复制代码</el-button>
          </div>
          <pre>{{ currentSample }}</pre>
        </div>
      </section>

      <section class="block">
        <h2>常用工具接入</h2>
        <p class="muted block-desc">Cherry Studio、Claude Code、Codex、OpenCode、编辑器插件都能直接接，每一项都有逐步配置（已用真实请求验证）。</p>
        <div class="grid grid-3 tool-grid">
          <router-link v-for="tool in toolDocs" :key="tool.id" :to="`/docs/${tool.id}`" class="card tool">
            <b>{{ tool.name }}</b>
            <p>{{ tool.summary }}</p>
          </router-link>
        </div>
        <p class="muted block-desc docs-more"><router-link to="/docs">全部接入文档与模型推荐 →</router-link></p>
      </section>

      <section id="topup" class="block">
        <h2>充值方式</h2>
        <div class="grid grid-2">
          <div class="card buy">
            <b>兑换码充值</b>
            <p>购买或领取兑换码后，在「我的 → 钱包与券」输入兑换码，金额立即充进你的账号，按量扣费、不过期。新注册账号的余额为 0。</p>
            <el-button type="primary" plain @click="goRedeem">去兑换</el-button>
          </div>
          <div class="card buy">
            <b>企业对公采购</b>
            <p>企业与团队可对公采购额度，我们发放对应金额的兑换码或直接充值到账号；批量开通令牌、定制额度与并发也可以谈。</p>
            <el-button type="primary" plain @click="router.push('/contact')">提交采购需求</el-button>
          </div>
        </div>
      </section>

      <section class="block">
        <h2>常见问题</h2>
        <el-collapse class="card faq">
          <el-collapse-item v-for="item in faqs" :key="item.q" :title="item.q" :name="item.q">
            <p>{{ item.a }}</p>
          </el-collapse-item>
        </el-collapse>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus';
import { computed, ref } from 'vue';
import { useRouter } from 'vue-router';
import ModelBrowser from '@/components/ModelBrowser.vue';
import PageHero from '@/components/PageHero.vue';
import { site } from '@/config/site';
import { isLoggedIn } from '@/store/user';
import { toolDocs } from '../docs';

const router = useRouter();

const steps = [
  { title: '注册账号', desc: '手机号注册并登录' },
  { title: '获取令牌', desc: '个人中心「Token 与 API」，首次进入自动开通' },
  { title: '兑换码充值', desc: '「我的 → 钱包与券」输入兑换码，立即到账' },
  { title: '发起调用', desc: '按 OpenAI 规范调用，替换接口地址与令牌' }
];

const samples = computed(() => [
  {
    key: 'curl',
    label: 'cURL',
    code: [
      `curl ${site.apiBaseUrl}/chat/completions \\`,
      '  -H "Authorization: Bearer sk-你的令牌" \\',
      '  -H "Content-Type: application/json" \\',
      `  -d '{"model": "qwen3.8-flash", "messages": [{"role": "user", "content": "你好"}]}'`
    ].join('\n')
  },
  {
    key: 'python',
    label: 'Python',
    code: [
      'from openai import OpenAI',
      '',
      `client = OpenAI(base_url="${site.apiBaseUrl}", api_key="sk-你的令牌")`,
      'resp = client.chat.completions.create(',
      '    model="qwen3.8-flash",',
      '    messages=[{"role": "user", "content": "帮我写一份本周工作周报"}],',
      ')',
      'print(resp.choices[0].message.content)'
    ].join('\n')
  },
  {
    key: 'node',
    label: 'Node.js',
    code: [
      "import OpenAI from 'openai';",
      '',
      `const client = new OpenAI({ baseURL: '${site.apiBaseUrl}', apiKey: 'sk-你的令牌' });`,
      'const resp = await client.chat.completions.create({',
      "  model: 'qwen3.8-flash',",
      "  messages: [{ role: 'user', content: '你好' }]",
      '});',
      'console.log(resp.choices[0].message.content);'
    ].join('\n')
  }
]);

const activeKey = ref('curl');
const currentSample = computed(() => samples.value.find(item => item.key === activeKey.value)?.code || '');

const faqs = [
  { q: '怎么计费？', a: '按实际调用的 Token 用量计费，各模型单价见上方模型列表，部分模型按输入长度或时段分档计价，以账单为准。' },
  { q: '怎么充值？', a: '在「我的 → 钱包与券」输入兑换码即可充值。兑换码可以通过企业对公采购获得，或在活动中领取；在线支付暂未开放。' },
  { q: '余额会过期吗？', a: '充进账号的余额不过期，按实际调用扣减。兑换码本身可能有兑换截止日期，请在截止前兑换。' },
  { q: '会保存我的请求内容吗？', a: '不保存请求和回复的正文，只记录调用时间、模型和用量用于计费；也不会用你的内容训练模型。' },
  { q: 'API Key 如何保管？', a: '令牌由使用者自行保管，请勿写入前端代码或公开仓库，不得转借、转售；如有泄露请在个人中心重新生成。' }
];

const goKey = () => {
  if (isLoggedIn()) {
    router.push({ path: '/user', query: { tab: 'dev' } });
  } else {
    router.push({ path: '/register', query: { redirect: '/user?tab=dev' } });
  }
};

const goRedeem = () => {
  router.push(isLoggedIn() ? { path: '/user', query: { tab: 'wallet' } } : { path: '/login', query: { redirect: '/user?tab=wallet' } });
};

const toSamples = () => document.getElementById('samples')?.scrollIntoView({ behavior: 'smooth' });

const copy = async (text: string) => {
  try {
    await navigator.clipboard.writeText(text);
    ElMessage.success('已复制');
  } catch {
    ElMessage.warning('浏览器不允许自动复制，请手动选择复制');
  }
};
</script>

<style scoped>
.api-page {
  padding-top: 28px;
}

.endpoint {
  padding: 22px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.endpoint-main {
  flex: 1 1 320px;
  min-width: 0;
}

.endpoint-label {
  display: block;
  font-size: 13px;
  color: var(--portal-text-2);
  margin-bottom: 6px;
}

.endpoint-url {
  font-family: var(--portal-mono);
  font-size: 18px;
  overflow-wrap: anywhere;
}

.endpoint-tip {
  margin: 8px 0 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--portal-text-2);
}

.endpoint-tip a {
  color: var(--primary);
  white-space: nowrap;
}

.endpoint-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.endpoint-actions .el-button + .el-button {
  margin-left: 0;
}

.steps {
  margin: 16px 0 0;
  padding: 0;
  list-style: none;
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.steps li {
  display: flex;
  gap: 10px;
  padding: 14px 16px;
  border-radius: var(--portal-radius);
  background: var(--surface-subtle);
}

.step-no {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  background: var(--primary);
  color: #fff;
  font-size: 13px;
  font-weight: 700;
}

.steps p {
  margin: 2px 0 0;
  font-size: 13px;
  color: var(--portal-text-2);
  line-height: 1.6;
}

.block {
  margin-top: 40px;
}

.block h2 {
  margin: 0 0 16px;
  font-size: 24px;
}

.block-head {
  display: flex;
  align-items: baseline;
  gap: 8px 16px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.block-head h2 {
  margin-bottom: 8px;
}

.block-head span {
  font-size: 13px;
}

.block :deep(.filter-bar) {
  margin-top: 0;
}

.block-desc {
  margin: -6px 0 16px;
  font-size: 14px;
  line-height: 1.7;
}

.code-card {
  overflow: hidden;
}

.code-tabs {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 8px 12px;
  border-bottom: 1px solid var(--portal-border);
}

.code-tabs button {
  border: none;
  background: none;
  padding: 6px 12px;
  border-radius: 6px;
  font: inherit;
  font-size: 14px;
  color: var(--portal-text-2);
  cursor: pointer;
}

.code-tabs button.active {
  background: var(--primary-soft);
  color: var(--primary);
}

.code-copy {
  margin-left: auto;
}

.code-card pre {
  margin: 0;
  padding: 18px 20px;
  background: #13212e;
  color: #d6e4f0;
  font-family: var(--portal-mono);
  font-size: 13px;
  line-height: 1.7;
  overflow-x: auto;
}

.tool,
.buy {
  padding: 20px;
}

.tool {
  display: block;
  color: var(--portal-text);
}

.docs-more {
  margin-top: 14px;
}

.docs-more a {
  color: var(--primary);
}

.tool p,
.buy p {
  margin: 8px 0 0;
  font-size: 14px;
  color: var(--portal-text-2);
  line-height: 1.7;
}

.buy .el-button {
  margin-top: 14px;
}

.faq {
  padding: 4px 20px;
}

.faq p {
  margin: 0;
  line-height: 1.8;
  color: var(--portal-text-2);
}

@media (max-width: 900px) {
  .steps {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .endpoint-url {
    font-size: 15px;
  }
}

@media (max-width: 640px) {
  /* 四步在手机上一行一步，两列太挤 */
  .steps {
    grid-template-columns: minmax(0, 1fr);
    gap: 8px;
  }

  .steps li {
    padding: 12px 14px;
  }

  .tool-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
  }

  .tool {
    padding: 14px;
  }

  .tool p {
    font-size: 13px;
  }

  /* 文字链接加大点击区域 */
  .endpoint-tip a,
  .docs-more a {
    display: inline-block;
    padding: 8px 0;
  }

  .endpoint-actions {
    width: 100%;
  }
}
</style>

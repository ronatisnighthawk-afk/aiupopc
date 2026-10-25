<template>
  <div>
    <PageHero
      kicker="统一接口 · 按量计费 · 国产大模型"
      title="Token 超市"
      desc="一个账号、一个令牌，调用平台接入的全部大模型。兼容 OpenAI 接口规范，替换接口地址和令牌即可使用；按实际用量计费，用量明细随时可查。"
    />

    <div class="container token-page">
      <div class="card endpoint">
        <div class="endpoint-main">
          <span class="endpoint-label">接口地址（Base URL）</span>
          <code class="endpoint-url">{{ site.apiBaseUrl }}</code>
        </div>
        <div class="endpoint-actions">
          <el-button @click="copy(site.apiBaseUrl)">复制地址</el-button>
          <el-button type="primary" @click="goKey">获取 API Key</el-button>
        </div>
      </div>

      <section class="block">
        <h2>四步接入</h2>
        <ol class="steps">
          <li v-for="(step, index) in steps" :key="step.title" class="card">
            <span class="step-no">{{ index + 1 }}</span>
            <b>{{ step.title }}</b>
            <p>{{ step.desc }}</p>
          </li>
        </ol>
      </section>

      <section class="block">
        <div class="block-head">
          <h2>调用示例</h2>
          <router-link to="/models" class="more-link">查看可用模型与价格 →</router-link>
        </div>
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
        <p class="muted block-desc">以下工具都支持 OpenAI 兼容接口：类型选「OpenAI 兼容」，填入接口地址和令牌，模型名填模型页上的模型标识。</p>
        <div class="grid grid-3">
          <div v-for="tool in tools" :key="tool.name" class="card tool">
            <b>{{ tool.name }}</b>
            <p>{{ tool.desc }}</p>
          </div>
        </div>
      </section>

      <section class="block">
        <h2>购买与充值</h2>
        <div class="grid grid-2">
          <div class="card buy">
            <b>按量计费</b>
            <p>按实际调用的 Token 用量扣费，各模型单价见「模型与价格」，以控制台账单为准。新注册账号的余额为 0，充值后即可调用。</p>
          </div>
          <div class="card buy">
            <b>企业对公采购</b>
            <p>目前暂未开放在线充值，企业与团队可对公采购额度、批量开通令牌，按需定制额度与并发。</p>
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
import PageHero from '@/components/PageHero.vue';
import { site } from '@/config/site';
import { isLoggedIn } from '@/store/user';

const router = useRouter();

const steps = [
  { title: '注册账号', desc: '手机号注册并登录本平台' },
  { title: '获取令牌', desc: '个人中心「Token 与 API」，首次进入自动开通并生成令牌' },
  { title: '选择模型', desc: '在「模型与价格」查看模型标识与单价' },
  { title: '发起调用', desc: '按 OpenAI 规范调用，替换接口地址与令牌即可' }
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

const tools = [
  { name: 'Cherry Studio', desc: '桌面对话客户端：设置 → 模型服务 → 添加 OpenAI 兼容服务。' },
  { name: 'OpenCode', desc: '开源编程助手：在配置里新增 OpenAI 兼容的提供商。' },
  { name: 'Dify', desc: '应用编排平台：模型供应商选「OpenAI-API-compatible」。' },
  { name: 'LangChain', desc: '使用 ChatOpenAI，设置 base_url 与 api_key。' },
  { name: 'OpenAI 官方 SDK', desc: 'Python / Node.js 等官方 SDK，修改 base_url 即可。' },
  { name: '自研应用', desc: '直接按 OpenAI Chat Completions 接口发 HTTP 请求。' }
];

const faqs = [
  { q: '怎么计费？', a: '按实际调用的 Token 用量计费，各模型单价见「模型与价格」，部分模型按输入长度或时段分档计价，以控制台账单为准。' },
  { q: '怎么充值？', a: '目前暂未开放在线充值。企业与团队可在「企业采购」提交需求，对公采购额度后充值到你的账号。' },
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
.token-page {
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

.endpoint-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.endpoint-actions .el-button + .el-button {
  margin-left: 0;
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
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.block-desc {
  margin: -6px 0 16px;
  font-size: 14px;
  line-height: 1.7;
}

.steps {
  margin: 0;
  padding: 0;
  list-style: none;
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.steps li {
  padding: 20px;
}

.step-no {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--primary-soft);
  color: var(--primary);
  font-weight: 700;
  margin-bottom: 10px;
}

.steps p {
  margin: 6px 0 0;
  font-size: 14px;
  color: var(--portal-text-2);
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
    grid-template-columns: minmax(0, 1fr);
  }

  .endpoint-url {
    font-size: 15px;
  }
}
</style>

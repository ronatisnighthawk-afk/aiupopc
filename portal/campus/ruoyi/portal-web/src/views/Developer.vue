<template>
  <div>
    <PageHero
      kicker="Token 超市"
      title="模型 API"
      desc="平台提供 OpenAI 兼容接口：注册一个账号，在个人中心拿到自动开通的令牌，即可统一调用模型超市中的全部大模型，无需分别与各模型厂商签约接入。"
    />

    <div class="container dev-page">
      <div class="card dev-endpoint">
        <div class="dev-endpoint-main">
          <span class="dev-label">接口地址（Base URL）</span>
          <code class="dev-url">{{ site.apiBaseUrl }}</code>
          <p class="dev-tip">给代码和工具用的地址，不是网页，浏览器直接打开会显示报错。复制后填进代码或 Cherry Studio 等工具里，<a href="#samples" @click.prevent="toSamples">看调用示例</a></p>
        </div>
        <div class="dev-endpoint-actions">
          <el-button @click="copy(site.apiBaseUrl)">复制地址</el-button>
          <el-button type="primary" @click="goKey">获取 API Key</el-button>
          <a :href="site.tokenConsoleUrl" target="_blank" rel="noopener" class="el-button el-button--primary is-plain">进入 Token 超市 ↗</a>
        </div>
      </div>

      <section class="dev-section">
        <SectionTitle seal="接" title="四步接入" />
        <ol class="dev-steps">
          <li v-for="(step, index) in steps" :key="step.title" class="card">
            <span class="dev-step-no">{{ index + 1 }}</span>
            <b>{{ step.title }}</b>
            <p>{{ step.desc }}</p>
          </li>
        </ol>
      </section>

      <section id="samples" class="dev-section">
        <SectionTitle seal="码" title="调用示例" desc="model 参数填写模型超市卡片上的模型标识" more-to="/models" more-text="查看可用模型" />
        <div class="card dev-code">
          <div class="dev-tabs">
            <button
              v-for="item in samples"
              :key="item.key"
              type="button"
              :class="{ active: activeKey === item.key }"
              @click="activeKey = item.key"
            >
              {{ item.label }}
            </button>
            <el-button class="dev-copy" size="small" @click="copy(currentSample)">复制代码</el-button>
          </div>
          <pre>{{ currentSample }}</pre>
        </div>
      </section>

      <section class="dev-section">
        <SectionTitle seal="问" title="常见问题" />
        <el-collapse class="card dev-faq">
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
import SectionTitle from '@/components/SectionTitle.vue';
import { site } from '@/config/site';

const router = useRouter();

const steps = [
  { title: '注册登录', desc: '注册并登录社区账号' },
  { title: '获取令牌', desc: '在个人中心「Token 与 API」查看自动开通的 API Key，妥善保管' },
  { title: '选择模型', desc: '在模型超市查看模型标识与价格' },
  { title: '发起调用', desc: '替换接口地址与令牌，按 OpenAI 规范调用' }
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
      '    messages=[{"role": "user", "content": "帮我写一份 OPC 创业计划书大纲"}],',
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
  { q: '怎么计费？', a: '按实际调用的 Token 用量计费，各模型单价见模型超市，以个人中心的用量记录为准。' },
  { q: '学生有什么优惠？', a: '完成学生认证的同学可以领取社区发放的模型调用额度；额度用完可以在个人中心申请追加。' },
  { q: '支持哪些开发工具？', a: '兼容 OpenAI 接口规范，可直接使用 OpenAI 官方 SDK、LangChain、Dify 等工具，只需替换接口地址与令牌。' },
  { q: 'API Key 如何保管？', a: '令牌由使用者自行保管，请勿写入前端代码或公开仓库，不得转借、转售；如有泄露请立即联系平台运营重置。' }
];

/** 令牌在个人中心「Token 与 API」自动开通（未登录会先去登录） */
const goKey = () => router.push('/user?tab=dev');

const toSamples = () => document.getElementById('samples')?.scrollIntoView({ behavior: 'smooth' });

const copy = async (text: string) => {
  try {
    await navigator.clipboard.writeText(text);
    ElMessage.success('已复制到剪贴板');
  } catch {
    ElMessage.warning('复制失败，请手动选择复制');
  }
};
</script>

<style scoped>
.dev-page {
  padding-bottom: 56px;
}

.dev-endpoint {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-top: -24px;
  padding: 20px 26px;
  box-shadow: none;
}

.dev-endpoint-main {
  flex: 1 1 auto;
  min-width: 0;
}

.dev-label {
  display: block;
  margin-bottom: 6px;
  font-size: 13px;
  color: var(--portal-text-2);
}

.dev-url {
  font-size: 16px;
  word-break: break-all;
}

.dev-tip {
  margin: 8px 0 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--portal-text-2);
}

.dev-tip a {
  color: var(--primary);
  white-space: nowrap;
}

.dev-endpoint-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  flex-shrink: 0;
}

.dev-endpoint-actions .el-button + .el-button {
  margin-left: 0;
}

.dev-section {
  padding-top: 48px;
}

.dev-steps {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.dev-steps li {
  padding: 20px;
}

.dev-steps li:hover {
  box-shadow: none;
}

.dev-step-no {
  width: 30px;
  height: 30px;
  margin-bottom: 12px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  font-weight: 600;
  color: #fff;
  background: var(--brand-teal);
}

.dev-steps b {
  font-size: 16px;
}

.dev-steps p {
  margin: 6px 0 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--portal-text-2);
}

.dev-code {
  overflow: hidden;
}

.dev-code:hover {
  box-shadow: none;
}

.dev-tabs {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 10px 14px;
  border-bottom: 1px solid var(--portal-border);
}

.dev-tabs button:not(.dev-copy) {
  padding: 6px 14px;
  border: none;
  border-radius: 6px;
  font: inherit;
  font-size: 14px;
  color: var(--portal-text-2);
  background: none;
  cursor: pointer;
}

.dev-tabs button.active {
  color: var(--c-primary);
  background: var(--primary-soft);
  font-weight: 600;
}

.dev-copy {
  margin-left: auto;
}

.dev-code pre {
  margin: 0;
  padding: 18px 20px;
  overflow-x: auto;
  font-family: var(--portal-mono);
  font-size: 13px;
  line-height: 1.7;
  color: #e8e1d6;
  background: #2a1d1b;
}

.dev-faq {
  padding: 4px 22px;
}

.dev-faq:hover {
  box-shadow: none;
}

.dev-faq p {
  margin: 0;
  line-height: 1.8;
  color: var(--portal-text-2);
}

@media (max-width: 860px) {
  .dev-endpoint {
    flex-direction: column;
    align-items: flex-start;
  }

  .dev-steps {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>

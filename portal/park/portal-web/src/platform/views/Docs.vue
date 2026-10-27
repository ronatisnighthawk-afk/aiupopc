<template>
  <div>
    <template v-if="doc">
      <PageHero kicker="接入文档" :title="doc.name" :desc="doc.summary" />
      <div class="container docs-page">
        <router-link to="/docs" class="back">← 全部接入文档</router-link>

        <div class="card meta">
          <div><span class="muted">类型</span><b>{{ doc.kind }}</b></div>
          <div><span class="muted">接口格式</span><b>{{ doc.protocol }}</b></div>
          <div class="meta-models">
            <span class="muted">推荐模型</span>
            <span class="model-tags">
              <span v-for="m in doc.models" :key="m" class="mini-tag mono">{{ m }}</span>
            </span>
          </div>
        </div>

        <ol class="doc-steps">
          <li v-for="(step, index) in doc.steps" :key="step.title" class="card doc-step">
            <div class="doc-step-head">
              <span class="step-no">{{ index + 1 }}</span>
              <b>{{ step.title }}</b>
            </div>
            <p v-if="step.text">{{ step.text }}</p>
            <div v-if="step.code" class="code-block">
              <div class="code-bar">
                <span class="mono">{{ step.codeLabel || '' }}</span>
                <el-button size="small" @click="copy(step.code)">复制</el-button>
              </div>
              <pre>{{ step.code }}</pre>
            </div>
          </li>
        </ol>

        <div v-if="doc.tips?.length" class="card tips">
          <b>说明</b>
          <ul>
            <li v-for="tip in doc.tips" :key="tip">{{ tip }}</li>
          </ul>
        </div>

        <section class="block">
          <h2>其他工具</h2>
          <div class="grid grid-3">
            <router-link v-for="item in others" :key="item.id" :to="`/docs/${item.id}`" class="card tool">
              <b>{{ item.name }}</b>
              <p>{{ item.summary }}</p>
            </router-link>
          </div>
        </section>
      </div>
    </template>

    <template v-else>
      <PageHero
        kicker="AIupOPC Token 超市"
        title="接入文档"
        desc="一个令牌调用平台接入的全部模型。下面是常用工具的接入方法，每一项配置都用真实请求验证过。"
      />
      <div class="container docs-page">
        <section class="block first">
          <h2>开始之前</h2>
          <ol class="prep">
            <li class="card">
              <span class="step-no">1</span>
              <div>
                <b>登录 Token 超市</b>
                <p>用 AIupOPC 账号一键登录，没有账号先免费注册。</p>
                <a :href="site.tokenConsoleUrl" class="el-button el-button--primary el-button--small">进入 Token 超市 ↗</a>
              </div>
            </li>
            <li class="card">
              <span class="step-no">2</span>
              <div>
                <b>创建 API Key</b>
                <p>在控制台「令牌」里新建，可以按项目分别建、分别设额度。</p>
              </div>
            </li>
            <li class="card">
              <span class="step-no">3</span>
              <div>
                <b>确认余额</b>
                <p>按实际用量从余额扣费；在「我的 → 钱包与券」用兑换码充值，企业可对公采购。</p>
                <router-link to="/user?tab=wallet" class="el-button el-button--small">去充值</router-link>
              </div>
            </li>
          </ol>
        </section>

        <section class="block">
          <h2>接口地址</h2>
          <div class="card endpoints">
            <div v-for="item in endpoints" :key="item.label" class="endpoint">
              <div>
                <b>{{ item.label }}</b>
                <p class="muted">{{ item.desc }}</p>
              </div>
              <div class="endpoint-url">
                <code>{{ item.url }}</code>
                <el-button size="small" @click="copy(item.url)">复制</el-button>
              </div>
            </div>
          </div>
        </section>

        <section class="block">
          <h2>常用工具</h2>
          <div class="grid grid-3 tool-grid">
            <router-link v-for="item in toolDocs" :key="item.id" :to="`/docs/${item.id}`" class="card tool">
              <span class="muted tool-kind">{{ item.kind }}</span>
              <b>{{ item.name }}</b>
              <p>{{ item.summary }}</p>
              <span class="tool-more">查看接入方法 →</span>
            </router-link>
          </div>
        </section>

        <section class="block">
          <h2>选哪个模型</h2>
          <div class="grid grid-2">
            <div v-for="item in modelGuide" :key="item.use" class="card guide">
              <b>{{ item.use }}</b>
              <span class="model-tags">
                <span v-for="m in item.models" :key="m" class="mini-tag mono">{{ m }}</span>
              </span>
              <p class="muted">{{ item.note }}</p>
            </div>
          </div>
          <p class="muted more-models">全部模型和计费方式见 <router-link to="/models">Token 超市</router-link>。</p>
        </section>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus';
import { computed } from 'vue';
import { useRoute } from 'vue-router';
import PageHero from '@/components/PageHero.vue';
import { site } from '@/config/site';
import { claudeBase, findToolDoc, modelGuide, openaiBase, toolDocs } from '../docs';

const route = useRoute();
const doc = computed(() => (route.params.id ? findToolDoc(String(route.params.id)) : undefined));
const others = computed(() => toolDocs.filter(item => item.id !== doc.value?.id));

const endpoints = [
  { label: 'OpenAI 兼容', desc: 'Cherry Studio、OpenCode、Cline、Codex、各类 SDK', url: openaiBase },
  { label: 'Claude 兼容', desc: 'Claude Code（地址不带 /v1）', url: claudeBase }
];

const copy = async (text: string) => {
  try {
    await navigator.clipboard.writeText(text);
    ElMessage.success('已复制');
  } catch {
    ElMessage.warning('复制失败，请手动选择复制');
  }
};
</script>

<style scoped>
.docs-page {
  padding-top: 24px;
  padding-bottom: 24px;
}

.back {
  display: inline-block;
  margin-bottom: 16px;
  color: var(--primary);
  font-size: 14px;
}

.block {
  margin-top: 36px;
}

.block.first {
  margin-top: 8px;
}

.block h2 {
  margin: 0 0 16px;
  font-size: 22px;
}

.mono {
  font-family: var(--portal-mono);
}

.meta {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr) minmax(0, 2fr);
  gap: 16px;
  padding: 18px 20px;
}

.meta > div {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.meta .muted {
  font-size: 13px;
}

.model-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.doc-steps {
  list-style: none;
  margin: 20px 0 0;
  padding: 0;
  display: grid;
  /* 列宽不随代码行变宽：长代码只在代码框里横向滚动，手机上不撑开页面 */
  grid-template-columns: minmax(0, 1fr);
  gap: 14px;
}

.doc-step {
  padding: 18px 20px;
  min-width: 0;
}

.doc-step-head {
  display: flex;
  align-items: center;
  gap: 10px;
}

.doc-step p {
  margin: 10px 0 0;
  color: var(--portal-text-2);
  line-height: 1.8;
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
  font-weight: 600;
}

.code-block {
  max-width: 100%;
  margin-top: 12px;
  border-radius: 8px;
  background: #13212e;
  overflow: hidden;
}

.code-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 6px 8px 6px 14px;
  border-bottom: 1px solid #253747;
  color: #9fb4c5;
  font-size: 12px;
  min-height: 36px;
}

.code-block pre {
  margin: 0;
  padding: 14px;
  color: #d6e4f0;
  font-family: var(--portal-mono);
  font-size: 13px;
  line-height: 1.7;
  overflow-x: auto;
  white-space: pre;
}

.tips {
  margin-top: 14px;
  padding: 16px 20px;
}

.tips ul {
  margin: 8px 0 0;
  padding-left: 20px;
  color: var(--portal-text-2);
  line-height: 1.9;
}

.prep {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.prep li {
  display: flex;
  gap: 12px;
  padding: 18px;
}

.prep p {
  margin: 6px 0 10px;
  color: var(--portal-text-2);
  font-size: 14px;
  line-height: 1.7;
}

.prep .el-button {
  text-decoration: none;
}

.endpoints {
  padding: 4px 20px;
}

.endpoint {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 0;
}

.endpoint + .endpoint {
  border-top: 1px solid var(--portal-border);
}

.endpoint p {
  margin: 4px 0 0;
  font-size: 13px;
}

.endpoint-url {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.endpoint-url code {
  font-family: var(--portal-mono);
  font-size: 14px;
  overflow-wrap: anywhere;
}

.tool {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 20px;
  color: var(--portal-text);
}

.tool p {
  margin: 0;
  color: var(--portal-text-2);
  line-height: 1.7;
  font-size: 14px;
}

.tool-kind {
  font-size: 12px;
}

.tool-more {
  margin-top: auto;
  color: var(--primary);
  font-size: 14px;
}

.guide {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 18px 20px;
}

.guide p {
  margin: 0;
  font-size: 13px;
}

.more-models {
  margin-top: 14px;
  font-size: 14px;
}

.more-models a {
  color: var(--primary);
}

@media (max-width: 900px) {
  .meta,
  .prep {
    grid-template-columns: minmax(0, 1fr);
  }

  .endpoint {
    flex-direction: column;
    align-items: flex-start;
  }

  .endpoint-url {
    width: 100%;
    justify-content: space-between;
  }

  .doc-step,
  .tips {
    padding: 16px;
  }
}

@media (max-width: 640px) {
  /* 六个工具在手机上排两列小卡 */
  .tool-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
  }

  .tool-grid .tool {
    padding: 14px;
  }

  .tool-grid .tool-kind,
  .tool-grid .tool-more {
    display: none;
  }

  .tool-grid .tool p {
    font-size: 13px;
  }
}
</style>

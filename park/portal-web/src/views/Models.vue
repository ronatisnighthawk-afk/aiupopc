<template>
  <div>
    <PageHero kicker="产品中心" title="模型广场" :desc="site.modelsDesc" />

    <div class="container">
      <ModelBrowser />

      <div class="card access-guide">
        <div>
          <h3>如何调用</h3>
          <ol>
            <li>登录后在个人中心「Token 与 API」获取令牌（API Key）</li>
            <li>接口地址填写 <code>{{ site.apiBaseUrl }}</code></li>
            <li>把模型卡片上的模型标识作为 <code>model</code> 参数传入</li>
          </ol>
        </div>
        <el-button type="primary" @click="router.push('/developer')">查看接入说明</el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router';
import ModelBrowser from '@/components/ModelBrowser.vue';
import PageHero from '@/components/PageHero.vue';
import { site } from '@/config/site';

const router = useRouter();
</script>

<style scoped>
.access-guide {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 24px 28px;
  margin-bottom: 56px;
}

.access-guide h3 {
  margin: 0 0 8px;
}

.access-guide ol {
  margin: 0;
  padding-left: 18px;
  line-height: 1.9;
  color: var(--portal-text-2);
}

@media (max-width: 640px) {
  .access-guide {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>

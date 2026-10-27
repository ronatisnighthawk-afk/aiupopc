<template>
  <footer class="p-footer">
    <div class="container p-footer-grid">
      <div class="p-footer-brand">
        <b>{{ site.name }}</b>
        <p>{{ site.slogan }}</p>
      </div>
      <div class="p-footer-col">
        <h4>产品</h4>
        <router-link to="/office">AI 办公</router-link>
        <router-link to="/models">Token 超市</router-link>
        <router-link to="/docs">接入文档</router-link>
        <router-link to="/compute">算力超市</router-link>
        <router-link to="/agents">智能体</router-link>
        <router-link v-if="site.studioUrl" to="/sso?target=studio">AIGC 创作</router-link>
        <router-link :to="{ path: '/models', hash: '#topup' }">充值方式</router-link>
      </div>
      <div class="p-footer-col">
        <h4>合作社区</h4>
        <a v-for="item in site.solutions" :key="item.url" :href="item.url" target="_blank" rel="noopener">{{ item.title }}</a>
      </div>
      <div class="p-footer-col">
        <h4>支持</h4>
        <router-link to="/contact">企业采购与合作</router-link>
        <router-link to="/agreement">用户服务协议</router-link>
        <router-link to="/privacy">隐私政策</router-link>
      </div>
    </div>
    <div class="container p-footer-bottom">
      <span>© {{ year }} {{ operator }}</span>
      <a v-if="site.icp" href="https://beian.miit.gov.cn/" target="_blank" rel="noopener">{{ site.icp }}</a>
      <span class="p-footer-note">产品名称与商标归各自权利人所有</span>
    </div>
  </footer>
</template>

<script setup lang="ts">
import { site } from '@/config/site';

const year = new Date().getFullYear();
const operator = '石家庄夜鹰电子商务有限公司';
</script>

<style scoped>
.p-footer {
  margin-top: 64px;
  padding: 40px 0 24px;
  background: var(--nav-bg);
  color: rgba(255, 255, 255, 0.78);
}

.p-footer-grid {
  display: grid;
  grid-template-columns: minmax(0, 2fr) repeat(3, minmax(0, 1fr));
  gap: 24px;
}

.p-footer-brand b {
  color: #fff;
  font-size: 18px;
}

.p-footer-brand p {
  margin: 10px 0 0;
  font-size: 14px;
  line-height: 1.7;
}

.p-footer-col {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.p-footer-col h4 {
  margin: 0 0 4px;
  color: #fff;
  font-size: 15px;
}

.p-footer-col a {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.78);
}

.p-footer-col a:hover,
.p-footer-bottom a:hover {
  color: #fff;
}

.p-footer-bottom {
  margin-top: 32px;
  padding-top: 18px;
  border-top: 1px solid rgba(255, 255, 255, 0.14);
  display: flex;
  flex-wrap: wrap;
  gap: 8px 20px;
  font-size: 13px;
}

.p-footer-bottom a {
  color: rgba(255, 255, 255, 0.78);
}

.p-footer-note {
  margin-left: auto;
}

@media (max-width: 900px) {
  .p-footer-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .p-footer-brand {
    grid-column: 1 / -1;
  }

  .p-footer-note {
    margin-left: 0;
  }
}
</style>

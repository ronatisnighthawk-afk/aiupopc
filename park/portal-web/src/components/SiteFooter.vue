<template>
  <footer class="site-footer">
    <XaSkyline class="footer-skyline" :sun="false" :birds="false" :hills="false" />
    <div class="footer-body">
      <div class="container footer-inner">
        <div class="footer-brand">
          <div class="footer-logo"><img :src="logo" :alt="site.name" /></div>
          <p>{{ site.description }}</p>
        </div>
        <div class="footer-col">
          <h4>社区服务</h4>
          <router-link to="/services">服务大厅</router-link>
          <router-link to="/policy">政策服务</router-link>
          <router-link to="/market">供需大厅</router-link>
          <router-link to="/activities">活动培训</router-link>
          <router-link to="/cases">成果案例</router-link>
        </div>
        <div class="footer-col">
          <h4>AI 能力中心</h4>
          <router-link to="/developer">Token 超市</router-link>
          <router-link to="/models">模型广场</router-link>
          <router-link to="/compute">算力超市</router-link>
          <router-link to="/agents">智能体广场</router-link>
          <a v-if="site.studioUrl" :href="site.studioUrl" target="_blank" rel="noopener">AIGC 创作平台 ↗</a>
        </div>
        <div class="footer-col">
          <h4>入驻与合作</h4>
          <router-link to="/settle">OPC 入驻</router-link>
          <router-link to="/cooperation?type=8">社区共建 / 预约演示</router-link>
          <router-link to="/notices">通知公告</router-link>
          <router-link to="/about">关于平台</router-link>
          <span v-if="site.contact.email">邮箱：{{ site.contact.email }}</span>
          <span v-if="site.contact.phone">电话：{{ site.contact.phone }}</span>
          <span v-if="site.contact.address">地址：{{ site.contact.address }}</span>
        </div>
      </div>
      <div class="footer-bottom">
        <span>{{ site.copyright }}</span>
        <router-link to="/agreement">用户服务协议</router-link>
        <router-link to="/privacy">隐私政策</router-link>
        <a v-if="site.icp" href="https://beian.miit.gov.cn/" target="_blank" rel="noopener">{{ site.icp }}</a>
      </div>
    </div>
  </footer>
</template>

<script setup lang="ts">
import logo from '@/assets/logo.svg';
import XaSkyline from '@/components/XaSkyline.vue';
import { site } from '@/config/site';
</script>

<style scoped>
.site-footer {
  margin-top: 24px;
  font-size: 14px;
}

.footer-skyline {
  height: 96px;
  margin-bottom: -1px;
  color: #12306f;
}

.footer-body {
  color: rgba(255, 255, 255, 0.72);
  background: linear-gradient(180deg, #12306f 0%, #0a1733 100%);
}

.footer-inner {
  display: grid;
  grid-template-columns: 1.6fr 1fr 1fr 1.2fr;
  gap: 36px;
  padding-top: 36px;
  padding-bottom: 36px;
}

.footer-logo {
  display: inline-flex;
  padding: 8px 14px;
  border-radius: 10px;
  background: #fff;
}

.footer-logo img {
  display: block;
  height: 56px;
}

.footer-brand p {
  max-width: 340px;
  margin: 16px 0 0;
  line-height: 1.8;
}

.footer-col {
  display: flex;
  flex-direction: column;
  gap: 10px;
  line-height: 1.6;
}

.footer-col h4 {
  margin: 0 0 6px;
  font-family: var(--portal-display);
  font-size: 16px;
  color: #fff;
}

.footer-col a:hover {
  color: #8fe3d1;
}

.footer-bottom a:hover {
  color: #8fe3d1;
}

.footer-bottom {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 8px 18px;
  padding: 16px 20px;
  text-align: center;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.45);
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

@media (max-width: 860px) {
  .footer-inner {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  .footer-inner {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>

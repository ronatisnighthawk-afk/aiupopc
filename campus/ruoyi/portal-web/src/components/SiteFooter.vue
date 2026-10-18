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
          <h4>成长路径</h4>
          <router-link to="/opc">OPC 成长路线</router-link>
          <router-link to="/jobs">任务广场</router-link>
          <router-link to="/works">作品广场</router-link>
          <router-link to="/news">政策风向标</router-link>
          <router-link to="/about">关于社区</router-link>
        </div>
        <div class="footer-col">
          <h4>AI 工具箱</h4>
          <router-link to="/models">模型超市</router-link>
          <router-link to="/agents">智能体广场</router-link>
          <router-link to="/developer">开发者中心</router-link>
          <a v-if="site.studioUrl" :href="site.studioUrl" target="_blank" rel="noopener">AIGC 创作台 ↗</a>
          <router-link to="/cooperation">企业合作</router-link>
        </div>
        <div class="footer-col">
          <h4>联系我们</h4>
          <span v-if="site.contact.email">邮箱：{{ site.contact.email }}</span>
          <span v-if="site.contact.phone">电话：{{ site.contact.phone }}</span>
          <span v-if="site.contact.address">地址：{{ site.contact.address }}</span>
          <router-link to="/cooperation?type=7">提交需求 / 合作咨询</router-link>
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
  grid-template-columns: 1.6fr 1fr 1fr 1.5fr;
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

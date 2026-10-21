<template>
  <footer class="site-footer">
    <div class="footer-body">
      <div class="container footer-inner">
        <div class="footer-brand">
          <router-link to="/" class="footer-logo"><img :src="logo" alt="" /><span>{{ site.name }}</span></router-link>
          <p>把手艺变成作品，让作品连接业务。<br />AI 工具、产业需求与创业服务，<br />在社区里找到你的下一步。</p>
          <a class="home-link" href="https://aiupopc.cn/" target="_blank" rel="noopener">AIupOPC 创新社区官网 ↗</a>
        </div>
        <div class="footer-col">
          <h4>社区服务</h4>
          <router-link to="/services">服务大厅</router-link>
          <router-link to="/policy">政策服务</router-link>
          <router-link to="/market">供需大厅</router-link>
          <router-link to="/activities">活动培训</router-link>
          <router-link to="/cases">社区案例</router-link>
          <router-link to="/works">作品展厅</router-link>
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
import { site } from '@/config/site';
const logo = '/brand-symbol.svg';

</script>

<style scoped>
.site-footer { margin-top: 0; font-size: 14px; }
.footer-body { color: #bdcedb; background: var(--nav-bg); }
.footer-inner { display: grid; grid-template-columns: 1.6fr 1fr 1fr 1.2fr; gap: 40px; padding-top: 48px; padding-bottom: 48px; }
.footer-logo { display: inline-flex; gap: 12px; align-items: center; color: #fff; font-size: 20px; font-weight: 600; }
.footer-logo img { display: block; height: 38px; width: 38px; }
.footer-brand p { max-width: 340px; margin: 20px 0 0; line-height: 1.85; font-size: 13px; }
.home-link { display: inline-block; margin-top: 20px; color: #a4d7ce; font-size: 12px; }
.home-link:hover { text-decoration: underline; text-underline-offset: 4px; }
.footer-col { display: flex; flex-direction: column; gap: 10px; line-height: 1.6; }
.footer-col h4 { margin: 0 0 10px; font-size: 14px; color: #fff; }
.footer-col a:hover, .footer-bottom a:hover { color: #fff; text-decoration: underline; text-underline-offset: 4px; }
.footer-bottom { display: flex; justify-content: center; flex-wrap: wrap; gap: 8px 24px; padding: 20px 24px; text-align: center; font-size: 12px; color: #a5bccd; border-top: 1px solid #2b455a; }
@media (max-width: 860px) { .footer-inner { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 32px; } }
@media (max-width: 560px) { .footer-inner { gap: 28px 20px; padding-top: 36px; padding-bottom: 36px; } .footer-brand { grid-column: 1 / -1; } .footer-brand p { max-width: none; } .footer-col a { padding: 4px 0; } .footer-bottom { justify-content: flex-start; text-align: left; padding: 20px; } }
</style>

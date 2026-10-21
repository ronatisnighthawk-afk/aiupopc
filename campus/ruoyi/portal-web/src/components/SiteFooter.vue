<template>
  <footer class="site-footer">
    <div class="footer-body">
      <div class="container footer-inner">
        <div class="footer-brand">
          <router-link to="/" class="footer-logo"><img :src="logo" alt="" /><span>{{ site.name }}</span></router-link>
          <p>把学习、AI 工具、作品与任务放在一起。<br />让每一次创作，都成为探索自己的下一步。</p>
        </div>
        <div class="footer-col">
          <h4>成长路径</h4>
          <router-link to="/opc">OPC 成长路线</router-link>
          <router-link to="/jobs">任务广场</router-link>
          <router-link to="/works">作品广场</router-link>
          <router-link to="/student-verify">学生认证</router-link>
          <router-link to="/news">政策风向标</router-link>
          <router-link to="/about">关于社区</router-link>
        </div>
        <div class="footer-col">
          <h4>AI 工具箱</h4>
          <router-link to="/models">模型超市</router-link>
          <router-link to="/agents">智能体广场</router-link>
          <router-link to="/developer">开发者中心</router-link>
          <router-link to="/compute">算力资源</router-link>
          <router-link v-if="site.studioUrl" to="/sso?target=studio">AIGC 创作台 ↗</router-link>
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
import { site } from '@/config/site';
const logo = '/brand-symbol.svg';

</script>

<style scoped>
.site-footer { margin-top: 0; font-size: 14px; }
.footer-body { color: var(--text-secondary); background: var(--page-bg); border-top: 1px solid var(--border); }
.footer-inner { display: grid; grid-template-columns: 1.6fr 1fr 1fr 1.2fr; gap: 40px; padding-top: 48px; padding-bottom: 48px; }
.footer-logo { display: inline-flex; gap: 12px; align-items: center; color: var(--text-primary); font-size: 19px; font-weight: 600; }
.footer-logo img { display: block; height: 38px; width: 38px; }
.footer-brand p { max-width: 340px; margin: 20px 0 0; line-height: 1.85; font-size: 13px; }
.footer-col { display: flex; flex-direction: column; gap: 10px; line-height: 1.6; }
.footer-col h4 { margin: 0 0 10px; font-size: 12px; color: var(--text-muted); }
.footer-col a { font-size: 12px; }
.footer-col a:hover, .footer-bottom a:hover { color: var(--primary); text-decoration: underline; text-underline-offset: 4px; }
.footer-bottom { display: flex; justify-content: center; flex-wrap: wrap; gap: 8px 24px; padding: 20px 24px; text-align: center; font-size: 11px; color: var(--text-muted); border-top: 1px solid var(--border); }
@media (max-width: 860px) { .footer-inner { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 32px; } }
@media (max-width: 560px) { .footer-inner { gap: 28px 20px; padding-top: 36px; padding-bottom: 36px; } .footer-brand { grid-column: 1 / -1; } .footer-brand p { max-width: none; } .footer-col a { padding: 4px 0; } .footer-bottom { justify-content: flex-start; text-align: left; padding: 20px; } }
</style>

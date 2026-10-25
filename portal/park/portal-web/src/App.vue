<template>
  <div class="app-shell">
    <a href="#main-content" class="skip-link">跳转到主要内容</a>
    <div v-if="site.demoNotice && !route.meta.bare" class="demo-notice">{{ site.demoNotice }}</div>
    <SiteHeader v-if="!route.meta.bare" />
    <main id="main-content" class="app-main" tabindex="-1">
      <router-view />
    </main>
    <SiteFooter v-if="!route.meta.bare && !route.meta.hideFooter" />
  </div>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router';
import SiteFooter from '@/components/SiteFooter.vue';
import SiteHeader from '@/components/SiteHeader.vue';
import { site } from '@/config/site';

const route = useRoute();
</script>

<style scoped>
.demo-notice {
  padding: 6px 16px;
  text-align: center;
  font-size: 12px;
  color: #7a4a00;
  background: #fff6db;
  border-bottom: 1px solid #f5e2a8;
}
</style>

<template>
  <div class="app-shell">
    <a href="#main-content" class="skip-link">跳转到主要内容</a>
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

const route = useRoute();
</script>

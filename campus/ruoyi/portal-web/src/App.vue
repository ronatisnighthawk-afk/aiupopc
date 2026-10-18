<template>
  <div class="app-shell">
    <SiteHeader v-if="!route.meta.bare" />
    <main class="app-main">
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

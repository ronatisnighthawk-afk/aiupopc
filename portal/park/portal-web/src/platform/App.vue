<template>
  <div class="app-shell">
    <a href="#main-content" class="skip-link">跳转到主要内容</a>
    <PlatformHeader v-if="!route.meta.bare" />
    <main id="main-content" class="app-main" tabindex="-1">
      <router-view />
    </main>
    <PlatformFooter v-if="!route.meta.bare" />
  </div>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router';
import PlatformFooter from './components/PlatformFooter.vue';
import PlatformHeader from './components/PlatformHeader.vue';

const route = useRoute();
</script>

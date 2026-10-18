<template>
  <section class="page-hero">
    <div class="container page-hero-inner">
      <span v-if="kicker" class="page-hero-kicker">{{ kicker }}</span>
      <h1>{{ title }}</h1>
      <p v-if="desc">{{ desc }}</p>
      <slot />
    </div>
    <XaSkyline class="page-hero-skyline" :sun="false" :birds="false" :hills="false" />
  </section>
</template>

<script setup lang="ts">
import XaSkyline from '@/components/XaSkyline.vue';

defineProps<{ title: string; desc?: string; kicker?: string }>();
</script>

<style scoped>
.page-hero-inner {
  position: relative;
  z-index: 1;
}

.page-hero-kicker {
  display: inline-block;
  margin-bottom: 14px;
  padding: 3px 12px;
  border-radius: 999px;
  font-size: 13px;
  letter-spacing: 1px;
  color: #d4e6ff;
  border: 1px solid rgba(212, 230, 255, 0.45);
}

.page-hero-skyline {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 120px;
  color: rgba(255, 255, 255, 0.1);
}
</style>

<template>
  <section class="page-hero">
    <div class="container page-hero-inner">
      <span v-if="kicker" class="page-hero-kicker">{{ kicker }}</span>
      <h1>{{ title }}</h1>
      <p v-if="desc">{{ desc }}</p>
      <slot />
    </div>
  </section>
</template>

<script setup lang="ts">
defineProps<{ title: string; desc?: string; kicker?: string }>();
</script>

<style scoped>
.page-hero-inner { position: relative; }
.page-hero-kicker { display: block; margin-bottom: 8px; color: var(--brand-teal); font-size: 12px; font-weight: 600; letter-spacing: .8px; }
</style>

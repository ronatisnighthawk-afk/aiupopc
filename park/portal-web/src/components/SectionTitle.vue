<template>
  <div class="xa-title" :class="{ 'xa-title--center': center }">
    <div class="xa-title-main">
      <span class="xa-seal">{{ seal }}</span>
      <div>
        <h2>{{ title }}</h2>
        <p v-if="desc">{{ desc }}</p>
      </div>
    </div>
    <router-link v-if="moreTo" :to="moreTo" class="more-link">{{ moreText || '查看全部' }} →</router-link>
  </div>
</template>

<script setup lang="ts">
defineProps<{ seal: string; title: string; desc?: string; center?: boolean; moreTo?: string; moreText?: string }>();
</script>

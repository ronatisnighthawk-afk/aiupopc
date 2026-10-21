<template>
  <span v-if="isSample" class="content-sample-badge">样例内容</span>
</template>

<script setup lang="ts">
import { computed } from 'vue';

const props = defineProps<{ text?: string | null }>();
// Only surface labels already present in supplied content; never infer a live order.
const isSample = computed(() => /样例|示例|演示|(?:^|[\s,，])demo(?:$|[\s,，])/i.test(props.text || ''));
</script>

<style scoped>
.content-sample-badge { display: inline-flex; align-items: center; flex-shrink: 0; padding: 2px 7px; border: 1px solid #d8bd98; border-radius: 3px; color: #80541f; background: #fbf3e5; font-size: 10px; line-height: 18px; font-weight: 500; }
</style>

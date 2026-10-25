<template>
  <div class="work-cover" :class="[`work-cover--t${track || 0}`, { 'work-cover--large': large }]">
    <span class="work-cover-type">{{ labelOf(workTypes, workType) || '作品' }}</span>
    <b class="work-cover-title">{{ title }}</b>
  </div>
</template>

<script setup lang="ts">
import { labelOf, workTypes } from '@/constants/dicts';

/** 自动生成的作品封面：底色按赛道区分，不需要上传图片 */
defineProps<{ title: string; workType: string; track?: string | null; large?: boolean }>();
</script>

<style scoped>
.work-cover { position: relative; overflow: hidden; display: flex; flex-direction: column; justify-content: space-between; aspect-ratio: 16 / 10; padding: 24px; color: #fff; background: #28435a; }
.work-cover::after { content: ''; position: absolute; width: 48%; aspect-ratio: 1; right: -8%; bottom: -34%; border: 24px solid rgba(255, 255, 255, .09); border-radius: 50%; pointer-events: none; }
.work-cover--t1 { background: #215f89; }
.work-cover--t2 { background: #315166; }
.work-cover--t3 { background: #356d60; }
.work-cover--t4 { background: #925a44; }
.work-cover-type { position: relative; z-index: 1; align-self: flex-start; padding-bottom: 6px; border-bottom: 1px solid rgba(255, 255, 255, .35); font-size: 12px; }
.work-cover-title { position: relative; z-index: 1; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; font-size: 21px; font-weight: 500; line-height: 1.55; letter-spacing: -.3px; }
.work-cover--large { aspect-ratio: 16 / 6; padding: 28px; }
.work-cover--large .work-cover-title { font-size: 28px; max-width: 80%; }
@media (max-width: 640px) { .work-cover--large { aspect-ratio: 16 / 9; padding: 20px; } .work-cover--large .work-cover-title { font-size: 24px; } }
</style>

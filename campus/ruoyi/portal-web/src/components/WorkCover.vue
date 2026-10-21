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
.work-cover { position: relative; overflow: hidden; display: flex; flex-direction: column; justify-content: space-between; aspect-ratio: 16 / 10; padding: 26px; color: #f8f5ed; background: #2b548b; border-radius: 5px; }
.work-cover--t1, .work-cover--tcampus { background: #2565b2; }
.work-cover--t2, .work-cover--tcity { background: #dd9979; color: #4c362d; }
.work-cover--t3, .work-cover--tculture { background: #d6e5cd; color: #345341; }
.work-cover--t4, .work-cover--tbusiness { background: #243b4c; color: #f8f5ed; }
.work-cover-type { align-self: flex-start; padding-bottom: 7px; border-bottom: 1px solid currentColor; font-size: 11px; opacity: .8; }
.work-cover-title { display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; font-size: 26px; font-weight: 500; line-height: 1.5; letter-spacing: -.6px; }
.work-cover--large { aspect-ratio: 16 / 6; padding: 28px; }
.work-cover--large .work-cover-title { font-size: 28px; max-width: 80%; }
@media (max-width: 640px) { .work-cover--large { aspect-ratio: 16 / 9; padding: 20px; } .work-cover--large .work-cover-title { font-size: 24px; } }
</style>

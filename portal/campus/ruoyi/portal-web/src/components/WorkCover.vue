<template>
  <div class="work-cover" :class="[`work-cover--t${track || 0}`, { 'work-cover--large': large, 'work-cover--image': cover }]">
    <img v-if="cover" :src="cover" alt="" class="work-cover-img" loading="lazy" />
    <!-- 《人工智能生成合成内容标识办法》：AIGC 作品在封面上显著标出「AI 生成」 -->
    <span v-if="ai" class="work-cover-ai" title="本内容由人工智能生成">AI 生成</span>
    <span class="work-cover-type">{{ labelOf(workTypes, workType) || '作品' }}</span>
    <b class="work-cover-title">{{ title }}</b>
  </div>
</template>

<script setup lang="ts">
import { labelOf, workTypes } from '@/constants/dicts';

/** 作品封面：成员提交的作品按赛道自动配色，不需要上传图片；AIGC 同步来的作品用视频封面并标「AI 生成」 */
defineProps<{ title: string; workType: string; track?: string | null; large?: boolean; cover?: string | null; ai?: boolean }>();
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
.work-cover--image { color: #fff; background: #1f2d3a; }
.work-cover--image::before { content: ''; position: absolute; inset: 0; z-index: 1; background: linear-gradient(to top, rgba(0, 0, 0, .68), rgba(0, 0, 0, .08) 62%); pointer-events: none; }
.work-cover--image::after { display: none; }
.work-cover--image .work-cover-type, .work-cover--image .work-cover-title { position: relative; z-index: 2; color: #fff; border-color: rgba(255, 255, 255, .5); }
.work-cover-img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; }
.work-cover-ai { position: absolute; top: 10px; right: 10px; z-index: 3; padding: 2px 8px; border-radius: 6px; font-size: 11px; color: #fff; background: rgba(0, 0, 0, .55); border: 1px solid rgba(255, 255, 255, .3); }
</style>

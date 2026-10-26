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
.work-cover--image { color: #fff; background: #1f2d3a; }
.work-cover--image::before { content: ''; position: absolute; inset: 0; z-index: 1; background: linear-gradient(to top, rgba(0, 0, 0, .68), rgba(0, 0, 0, .08) 62%); pointer-events: none; }
.work-cover--image::after { display: none; }
.work-cover--image .work-cover-type, .work-cover--image .work-cover-title { position: relative; z-index: 2; color: #fff; border-color: rgba(255, 255, 255, .5); }
.work-cover-img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; }
.work-cover-ai { position: absolute; top: 10px; right: 10px; z-index: 3; padding: 2px 8px; border-radius: 6px; font-size: 11px; color: #fff; background: rgba(0, 0, 0, .55); border: 1px solid rgba(255, 255, 255, .3); }
</style>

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
.work-cover {
  position: relative;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  aspect-ratio: 16 / 10;
  padding: 14px 16px;
  color: #fff;
  background: linear-gradient(135deg, #4b5563, #1f2937);
}

/* 装饰：右上角两个半透明的圆 */
.work-cover::before,
.work-cover::after {
  content: '';
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.12);
}

.work-cover::before {
  width: 58%;
  aspect-ratio: 1;
  top: -22%;
  right: -14%;
}

.work-cover::after {
  width: 30%;
  aspect-ratio: 1;
  top: 30%;
  right: 18%;
  background: rgba(255, 255, 255, 0.08);
}

.work-cover--t1 {
  background: linear-gradient(135deg, #2a6df4, #0f9b8a);
}

.work-cover--t2 {
  background: linear-gradient(135deg, #3b2fc9, #2a6df4);
}

.work-cover--t3 {
  background: linear-gradient(135deg, #0f9b8a, #6aa84f);
}

.work-cover--t4 {
  background: linear-gradient(135deg, #ff7a45, #e8457a);
}

.work-cover-type {
  position: relative;
  z-index: 1;
  align-self: flex-start;
  padding: 2px 10px;
  border-radius: 999px;
  font-size: 12px;
  background: rgba(255, 255, 255, 0.2);
}

.work-cover-title {
  position: relative;
  z-index: 1;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  font-size: 18px;
  line-height: 1.4;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.15);
}

.work-cover--large {
  aspect-ratio: 16 / 7;
  padding: 22px 26px;
}

.work-cover--large .work-cover-title {
  font-size: 26px;
}
</style>

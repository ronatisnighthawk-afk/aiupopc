<template>
  <router-link :to="`/works/${work.workId}`" class="card card--lift work-card">
    <WorkCover :title="work.title" :work-type="work.workType" :track="work.track" />
    <div class="work-body">
      <div class="work-meta">
        <span class="work-author">
          {{ work.authorName }}
          <i v-if="work.authorVerified" class="verified" title="已通过学生认证">✓</i>
        </span>
        <span class="muted">{{ work.viewCount || 0 }} 次浏览</span>
      </div>
      <div class="work-tags">
        <span v-if="work.track" class="mini-tag mini-tag--track">{{ labelOf(studentTracks, work.track) }}</span>
        <span v-for="tag in splitTags(work.tags || '').slice(0, 2)" :key="tag" class="mini-tag">{{ tag }}</span>
      </div>
    </div>
  </router-link>
</template>

<script setup lang="ts">
import type { WorkItem } from '@/api/portal';
import WorkCover from '@/components/WorkCover.vue';
import { labelOf, splitTags, studentTracks } from '@/constants/dicts';

defineProps<{ work: WorkItem }>();
</script>

<style scoped>
.work-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 0;
}

.work-body {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px 14px 14px;
}

.work-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 13px;
}

.work-author {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-weight: 600;
  color: var(--portal-text);
}

.verified {
  width: 16px;
  height: 16px;
  display: inline-grid;
  place-items: center;
  border-radius: 50%;
  font-size: 11px;
  font-style: normal;
  color: #fff;
  background: var(--c-mint);
}

.work-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  min-height: 22px;
}

.mini-tag--track {
  color: var(--c-mint-deep);
  background: #e9f7f4;
}
</style>

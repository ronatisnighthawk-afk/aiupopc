<template>
  <router-link :to="`/works/${work.workId}`" class="card card--lift work-card">
    <WorkCover :title="work.title" :work-type="work.workType" :track="work.track" :cover="work.coverUrl" :ai="work.source === 'aigc'" />
    <div class="work-body">
      <div class="work-title-row"><h3>{{ work.title }}</h3><ContentSampleBadge :text="[work.title, work.tags].filter(Boolean).join(' ')" /></div>
      <p v-if="work.description" class="work-description">{{ work.description }}</p>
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
import ContentSampleBadge from '@/components/ContentSampleBadge.vue';
import { labelOf, splitTags, studentTracks } from '@/constants/dicts';

defineProps<{ work: WorkItem }>();
</script>

<style scoped>
.work-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 0;
  border: 0;
  border-radius: 0;
  background: transparent;
}

.work-body {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 18px 0 0;
}

.work-title-row { display: flex; align-items: flex-start; flex-wrap: wrap; gap: 8px; }
.work-title-row h3 { flex: 1; min-width: 120px; margin: 0; font-size: 17px; line-height: 1.6; font-weight: 500; }
.work-card:hover .work-title-row h3 { color: var(--primary); }
.work-description { margin: 0; font-size: 12px; line-height: 1.9; color: var(--text-secondary); display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.work-card:hover { background: transparent; }

.work-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 11px;
}

.work-author {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-weight: 500;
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
  background: var(--teal-soft);
}
</style>

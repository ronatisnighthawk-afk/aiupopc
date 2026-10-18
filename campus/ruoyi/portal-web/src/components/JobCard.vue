<template>
  <router-link :to="`/jobs/${job.jobId}`" class="card job-card">
    <div class="job-main">
      <div class="job-title-row">
        <h3>{{ job.title }}</h3>
        <span class="job-salary">{{ job.salary || '面议' }}</span>
      </div>
      <div class="job-tags">
        <span class="tag" :class="{ 'tag--blue': job.jobType === '2', 'tag--gold': job.jobType === '3' }">
          {{ labelOf(jobTypes, job.jobType) || '岗位' }}
        </span>
        <span v-if="job.track" class="mini-tag mini-tag--track">{{ labelOf(studentTracks, job.track) }}</span>
        <span v-if="job.city" class="mini-tag">{{ job.city }}</span>
        <span v-if="job.education" class="mini-tag">{{ job.education }}</span>
        <span v-if="job.experience" class="mini-tag">{{ job.experience }}</span>
        <span v-for="tag in splitTags(job.tags).slice(0, 2)" :key="tag" class="mini-tag">{{ tag }}</span>
      </div>
    </div>
    <div class="job-side">
      <b>{{ job.company }}</b>
      <span v-if="job.deadline" class="muted">{{ job.deadline }} 截止</span>
      <span v-else class="muted">{{ formatDate(job.publishTime) }} 发布</span>
    </div>
  </router-link>
</template>

<script setup lang="ts">
import type { JobItem } from '@/api/portal';
import { jobTypes, studentTracks, labelOf, splitTags } from '@/constants/dicts';
import { formatDate } from '@/utils/format';

defineProps<{ job: JobItem }>();
</script>

<style scoped>
.mini-tag--track {
  color: var(--c-mint-deep);
  background: #e9f7f4;
}

.job-card {
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 18px 22px;
}

.job-main {
  flex: 1;
  min-width: 0;
}

.job-title-row {
  display: flex;
  align-items: baseline;
  gap: 16px;
}

.job-title-row h3 {
  margin: 0;
  min-width: 0;
  font-size: 17px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.job-card:hover h3 {
  color: var(--c-primary);
}

.job-salary {
  flex-shrink: 0;
  font-size: 16px;
  font-weight: 700;
  color: var(--c-primary);
}

.job-tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 10px;
}

.job-side {
  width: 220px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 6px;
  text-align: right;
  font-size: 13px;
}

.job-side b {
  max-width: 100%;
  font-size: 14px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

@media (max-width: 640px) {
  .job-card {
    flex-direction: column;
    align-items: stretch;
    gap: 10px;
  }

  .job-side {
    width: auto;
    align-items: flex-start;
    text-align: left;
  }
}
</style>

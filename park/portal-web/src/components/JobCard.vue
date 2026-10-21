<template>
  <router-link :to="`/market/${job.jobId}`" class="card job-card">
    <div class="job-main">
      <div class="job-title-row">
        <h3>{{ job.title }}</h3>
        <span class="job-salary">{{ job.salary || '面议' }}</span>
      </div>
      <div class="job-tags">
        <span v-if="site.demoNotice" class="sample-marker">示例需求</span>
        <span class="tag" :class="jobTypeClass(job.jobType)">
          {{ labelOf(jobTypes, job.jobType) || '需求' }}
        </span>
        <span v-if="job.track" class="mini-tag mini-tag--track">{{ labelOf(trackOptions, job.track) }}</span>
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
import { site } from '@/config/site';
import { jobTypeClass, jobTypes, labelOf, splitTags, trackOptions } from '@/constants/dicts';
import { formatDate } from '@/utils/format';

defineProps<{ job: JobItem }>();
</script>

<style scoped>
.mini-tag--track {
  color: var(--c-mint-deep);
  background: var(--teal-soft);
}

.job-card {
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 20px 24px;
  background: #fffdf9;
  border-radius: 8px;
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
  font-size: 16px;
  line-height: 1.55;
  overflow-wrap: anywhere;
}

.job-card:hover h3 {
  color: var(--c-primary);
  text-decoration: underline;
  text-underline-offset: 4px;
}

.job-salary {
  flex-shrink: 0;
  font-size: 16px;
  font-variant-numeric: tabular-nums;
  font-weight: 600;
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
  width: 180px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 6px;
  text-align: right;
  font-size: 13px;
}

.sample-marker { color: #88533f; font-size: 10px; padding-right: 2px; white-space: nowrap; }

.job-side b {
  max-width: 100%;
  font-size: 14px;
  overflow-wrap: anywhere;
}

@media (max-width: 640px) {
  .job-card {
    flex-direction: column;
    align-items: stretch;
    gap: 10px;
    padding: 18px;
  }

  .job-title-row { flex-wrap: wrap; gap: 8px; }

  .job-side {
    width: auto;
    align-items: flex-start;
    text-align: left;
  }
}
</style>

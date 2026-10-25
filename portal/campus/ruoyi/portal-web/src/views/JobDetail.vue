<template>
  <div class="container detail-page">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/jobs' }">任务广场</el-breadcrumb-item>
      <el-breadcrumb-item>任务详情</el-breadcrumb-item>
    </el-breadcrumb>

    <div v-loading="loading" class="job-detail">
      <template v-if="job">
        <div class="card job-head">
          <div class="job-head-main">
            <div class="job-head-tags">
              <ContentSampleBadge :text="[job.title, job.tags, job.company].filter(Boolean).join(' ')" />
              <span class="tag" :class="{ 'tag--blue': job.jobType === '2', 'tag--gold': job.jobType === '3' }">
                {{ labelOf(jobTypes, job.jobType) || '岗位' }}
              </span>
              <span v-if="job.track" class="tag tag--blue">{{ labelOf(studentTracks, job.track) }}</span>
            </div>
            <h1>{{ job.title }}</h1>
            <div class="job-salary">{{ job.salary || '面议' }}</div>
            <div class="job-facts">
              <span><XaIcon name="location" />{{ job.city || '线上交付' }}</span>
              <span v-if="job.education"><XaIcon name="policy" />{{ job.education }}</span>
              <span v-if="job.experience"><XaIcon name="clock" />{{ job.experience }}</span>
              <span v-if="job.headcount"><XaIcon name="users" />需求 {{ job.headcount }} 人</span>
              <span v-if="job.deadline"><XaIcon name="clock" />{{ job.deadline }} 截止报名</span>
            </div>
          </div>
          <div class="job-head-side">
            <b>{{ job.company }}</b>
            <span class="muted">{{ formatDate(job.publishTime) }} 发布 · {{ (job.viewCount || 0) + 1 }} 次浏览</span>
            <el-button type="primary" size="large" @click="openApply">
              {{ job.jobType === '3' ? '报名承接' : '立即报名' }}
            </el-button>
          </div>
        </div>

        <div class="job-body">
          <div class="card job-desc">
            <h2>任务说明</h2>
            <div class="rich-content" v-html="safeDescription"></div>
            <div v-if="tags.length" class="job-tags">
              <span v-for="tag in tags" :key="tag" class="mini-tag">{{ tag }}</span>
            </div>
          </div>
          <aside class="card job-notice">
            <h3>报名须知</h3>
            <ol>
              <li>报名需要登录并完成学生认证，填写的信息只用于这次任务对接。</li>
              <li>社区会尽快反馈初筛结果，进度在「个人中心 → 任务报名」查看。</li>
              <li>报酬由发布方和承接的同学直接结算，社区不经手资金。</li>
              <li>社区不向学生收取任何费用，遇到要求先交钱的任务请举报。</li>
            </ol>
          </aside>
        </div>
      </template>
      <el-empty v-else-if="!loading" description="任务不存在或已下线" />
    </div>

    <JobApplyDialog v-model="applyVisible" :job="job" />
  </div>
</template>

<script setup lang="ts">
import DOMPurify from 'dompurify';
import { computed, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import ContentSampleBadge from '@/components/ContentSampleBadge.vue';
import { getJob, type JobItem } from '@/api/portal';
import JobApplyDialog from '@/components/JobApplyDialog.vue';
import XaIcon from '@/components/XaIcon.vue';
import { useLoginGate } from '@/composables/useLoginGate';
import { useStudentGate } from '@/composables/useStudentGate';
import { jobTypes, labelOf, splitTags, studentTracks } from '@/constants/dicts';
import { formatDate } from '@/utils/format';

const route = useRoute();
const requireLogin = useLoginGate();
const requireStudent = useStudentGate();
const loading = ref(true);
const job = ref<JobItem | null>(null);
const applyVisible = ref(false);

const safeDescription = computed(() => DOMPurify.sanitize(job.value?.description || '<p>暂无描述</p>'));
const tags = computed(() => splitTags(job.value?.tags));

const openApply = async () => {
  if (requireLogin('请先登录后再报名') && (await requireStudent('报名任务'))) {
    applyVisible.value = true;
  }
};

const load = async () => {
  loading.value = true;
  try {
    const res = await getJob(String(route.params.id));
    job.value = res.data;
  } catch {
    job.value = null;
  } finally {
    loading.value = false;
  }
};

watch(() => route.params.id, load, { immediate: true });
</script>

<style scoped>
.job-detail {
  min-height: 320px;
}

.job-head {
  display: flex;
  gap: 32px;
  padding: 28px 32px;
  border-top: 3px solid var(--c-primary);
}

.job-head:hover {
  box-shadow: none;
}

.job-head-main {
  flex: 1;
  min-width: 0;
}

.job-head-tags {
  display: flex;
  gap: 8px;
}

.job-head h1 {
  margin: 12px 0 8px;
  font-family: var(--portal-display);
  font-size: 28px;
  line-height: 1.4;
}

.job-salary {
  font-size: 22px;
  font-weight: 600;
  color: var(--c-primary);
}

.job-facts {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  margin-top: 14px;
  font-size: 14px;
  color: var(--portal-text-2);
}

.job-facts span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.job-head-side {
  width: 260px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  justify-content: center;
  gap: 10px;
  text-align: right;
  font-size: 13px;
}

.job-head-side b {
  font-size: 16px;
}

.job-body {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 20px;
  margin-top: 20px;
  align-items: start;
}

.job-desc {
  padding: 26px 32px;
}

.job-desc:hover,
.job-notice:hover {
  box-shadow: none;
}

.job-desc h2 {
  margin: 0 0 14px;
  font-family: var(--portal-display);
  font-size: 20px;
}

.job-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 18px;
}

.job-notice {
  padding: 22px 24px;
  background: #fffaf3;
}

.job-notice h3 {
  margin: 0 0 12px;
  font-family: var(--portal-display);
}

.job-notice ol {
  margin: 0;
  padding-left: 18px;
  font-size: 13px;
  line-height: 1.9;
  color: var(--portal-text-2);
}

@media (max-width: 860px) {
  .job-head {
    flex-direction: column;
    gap: 16px;
    padding: 22px;
  }

  .job-head-side {
    width: auto;
    align-items: flex-start;
    text-align: left;
  }

  .job-body {
    grid-template-columns: minmax(0, 1fr);
  }

  .job-desc {
    padding: 22px;
  }
}
</style>

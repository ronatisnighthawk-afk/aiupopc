<template>
  <div class="container detail-page">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/market' }">供需大厅</el-breadcrumb-item>
      <el-breadcrumb-item>需求详情</el-breadcrumb-item>
    </el-breadcrumb>

    <div v-loading="loading" class="job-detail">
      <template v-if="job">
        <div class="card job-head">
          <div class="job-head-main">
            <div class="job-head-tags">
              <span class="tag" :class="jobTypeClass(job.jobType)">
                {{ labelOf(jobTypes, job.jobType) || '需求' }}
              </span>
              <span v-if="job.track" class="tag tag--blue">{{ labelOf(trackOptions, job.track) }}</span>
            </div>
            <h1>{{ job.title }}</h1>
            <div class="job-salary">{{ job.salary || '面议' }}</div>
            <div class="job-facts">
              <span><XaIcon name="location" />{{ job.city || '线上交付' }}</span>
              <span v-if="job.education"><XaIcon name="policy" />{{ job.education }}</span>
              <span v-if="job.experience"><XaIcon name="clock" />{{ job.experience }}</span>
              <span v-if="job.headcount"><XaIcon name="users" />{{ isRecruit ? `招聘 ${job.headcount} 人` : `承接名额 ${job.headcount} 个` }}</span>
              <span v-if="job.deadline"><XaIcon name="clock" />{{ job.deadline }} 截止报名</span>
            </div>
          </div>
          <div class="job-head-side">
            <b>{{ job.company }}</b>
            <span class="muted">{{ formatDate(job.publishTime) }} 发布 · {{ (job.viewCount || 0) + 1 }} 次浏览</span>
            <el-button type="primary" size="large" @click="openApply">
              {{ isRecruit ? '投递简历' : '报名承接' }}
            </el-button>
          </div>
        </div>

        <div class="job-body">
          <div class="card job-desc">
            <h2>{{ isRecruit ? '岗位说明' : '需求说明' }}</h2>
            <div class="rich-content" v-html="safeDescription"></div>
            <div v-if="tags.length" class="job-tags">
              <span v-for="tag in tags" :key="tag" class="mini-tag">{{ tag }}</span>
            </div>
          </div>
          <aside class="card job-notice">
            <h3>{{ isRecruit ? '投递须知' : '承接须知' }}</h3>
            <ol v-if="isRecruit">
              <li>投递需要登录，填写的信息只用于这次招聘对接。</li>
              <li>处理进度在「个人中心 → 承接与投递」查看。</li>
              <li>平台不向求职者收取任何费用，遇到要求先交钱的岗位请举报。</li>
            </ol>
            <ol v-else>
              <li>承接需要先入驻社区，报名信息只用于这次需求对接。</li>
              <li>发布方或运营方选定承接方后，进度在「个人中心 → 承接与投递」查看。</li>
              <li>交付与验收按双方约定执行，平台全程留痕，验收结果计入 OPC 信用。</li>
              <li>平台不向承接方收取任何费用，遇到要求先交钱的需求请举报。</li>
            </ol>
          </aside>
        </div>
      </template>
      <el-empty v-else-if="!loading" description="需求不存在或已下线" />
    </div>

    <JobApplyDialog v-model="applyVisible" :job="job" />
  </div>
</template>

<script setup lang="ts">
import DOMPurify from 'dompurify';
import { computed, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { getJob, type JobItem } from '@/api/portal';
import JobApplyDialog from '@/components/JobApplyDialog.vue';
import XaIcon from '@/components/XaIcon.vue';
import { useLoginGate } from '@/composables/useLoginGate';
import { useSettleGate } from '@/composables/useSettleGate';
import { jobTypeClass, jobTypes, labelOf, splitTags, trackOptions } from '@/constants/dicts';
import { formatDate } from '@/utils/format';

const route = useRoute();
const requireLogin = useLoginGate();
const requireSettled = useSettleGate();
const loading = ref(true);
const job = ref<JobItem | null>(null);
const applyVisible = ref(false);

const safeDescription = computed(() => DOMPurify.sanitize(job.value?.description || '<p>暂无描述</p>'));
const tags = computed(() => splitTags(job.value?.tags));
/** 人才招聘走投递简历，不需要入驻 */
const isRecruit = computed(() => job.value?.jobType === '6');

const openApply = async () => {
  if (!requireLogin(isRecruit.value ? '请先登录后再投递' : '请先登录后再报名承接')) {
    return;
  }
  if (isRecruit.value || (await requireSettled('承接需求'))) {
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
  font-weight: 700;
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

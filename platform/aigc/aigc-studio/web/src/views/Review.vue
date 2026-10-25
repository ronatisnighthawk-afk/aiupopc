<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>作品审核</h1>
        <p>用户发布到灵感广场的作品，审核通过后才会公开展示；驳回时作者会在「我的作品」里看到原因。</p>
      </div>
    </div>

    <div class="toolbar">
      <div class="seg">
        <button v-for="t in tabs" :key="t.value" type="button" :class="{ on: tab === t.value }" @click="tab = t.value">
          {{ t.label }}<span v-if="t.value === 'pending' && pending" class="n">{{ pending }}</span>
        </button>
      </div>
    </div>

    <div v-if="loading" class="empty panel">加载中…</div>
    <div v-else-if="!jobs.length" class="empty panel">{{ emptyText }}</div>
    <div v-else class="review-list">
      <article v-for="job in jobs" :key="job.id" class="review-item panel">
        <video :src="job.video_url" :poster="job.poster_url || undefined" controls preload="none" playsinline></video>
        <div class="info">
          <div class="meta">
            <span class="tag ai-tag">AI 生成</span>
            <span class="tag">{{ ({ edu: '校园版', ai: 'AI 平台' })[job.edition] || '园区/政府版' }}</span>
            <span class="tag">{{ job.mode_label }}</span>
            <span class="tag">{{ job.model_label }}</span>
            <span class="muted">{{ job.author }} · {{ timeAgo(job.created_at) }}</span>
          </div>
          <p class="prompt">{{ job.prompt || '（无提示词）' }}</p>
          <p v-if="job.review_note" class="note">驳回原因：{{ job.review_note }}</p>
          <div v-if="tab === 'pending'" class="actions">
            <button type="button" class="btn btn-sm btn-primary" :disabled="busy === job.id" @click="review(job, true)">通过</button>
            <button type="button" class="btn btn-sm btn-ghost btn-danger" :disabled="busy === job.id" @click="review(job, false)">驳回</button>
          </div>
          <div v-else-if="tab === 'approved'" class="actions">
            <button type="button" class="btn btn-sm btn-ghost btn-danger" :disabled="busy === job.id" @click="review(job, false)">撤下</button>
          </div>
        </div>
      </article>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue';
import { api } from '@/api';
import { state, timeAgo, toast } from '@/store';

const tabs = [
  { value: 'pending', label: '待审核' },
  { value: 'approved', label: '已通过' },
  { value: 'rejected', label: '未通过' }
];
const tab = ref('pending');
const jobs = ref([]);
const pending = ref(0);
const loading = ref(false);
const busy = ref('');

const emptyText = computed(
  () => ({ pending: '没有待审核的作品', approved: '还没有审核通过的作品', rejected: '没有被驳回的作品' })[tab.value]
);

const syncPending = n => {
  pending.value = n;
  if (state.user) state.user.pending_reviews = n;
};

const load = async () => {
  loading.value = true;
  try {
    const data = await api.get(`/api/admin/reviews?status=${tab.value}`);
    jobs.value = data.jobs;
    syncPending(data.pending);
  } catch (e) {
    jobs.value = [];
    toast(e.message, 'error');
  } finally {
    loading.value = false;
  }
};

const review = async (job, approve) => {
  let note = '';
  if (!approve) {
    note = window.prompt('驳回原因（作者会看到）', '内容不符合社区规范');
    if (note === null) return;
  }
  busy.value = job.id;
  try {
    const res = await api.post(`/api/admin/jobs/${job.id}/review`, { approve, note });
    syncPending(res.pending);
    jobs.value = jobs.value.filter(j => j.id !== job.id);
    toast(approve ? '已通过，作品已出现在灵感广场' : '已驳回', 'success');
  } catch (e) {
    toast(e.message, 'error');
  } finally {
    busy.value = '';
  }
};

watch(tab, load);
onMounted(load);
</script>

<style scoped>
.toolbar {
  margin-bottom: 16px;
}

.empty {
  padding: 40px 16px;
  text-align: center;
  color: var(--text-3);
}

.review-list {
  display: grid;
  gap: 14px;
}

.review-item {
  display: grid;
  grid-template-columns: minmax(0, 360px) minmax(0, 1fr);
  gap: 16px;
  padding: 14px;
}

.review-item video {
  width: 100%;
  border-radius: 10px;
  background: #000;
  aspect-ratio: 16 / 9;
}

.info {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
}

.meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  font-size: 12px;
}

.ai-tag {
  color: var(--brand-2);
  background: var(--teal-soft);
}

.prompt {
  margin: 0;
  line-height: 1.7;
  color: var(--text-2);
  word-break: break-word;
}

.note {
  margin: 0;
  font-size: 13px;
  color: var(--danger);
}

.actions {
  display: flex;
  gap: 10px;
  margin-top: auto;
}

@media (max-width: 760px) {
  .review-item {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>

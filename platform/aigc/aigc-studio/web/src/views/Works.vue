<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>我的作品</h1>
        <p>{{ loadError ? '作品记录暂未更新。' : loading && !jobs.length ? '正在加载作品记录。' : `共 ${counts.total || 0} 个作品。` }}查看进度、复用参数。作品默认只有自己能看到，满意的可以发布到作品展厅，审核通过后公开。</p>
      </div>
      <router-link to="/create" class="btn btn-primary">去创作</router-link>
    </div>

    <div class="toolbar">
      <div class="seg">
        <button v-for="t in tabs" :key="t.value" type="button" :class="{ on: tab === t.value }" :aria-pressed="tab === t.value" @click="switchTab(t.value)">
          {{ t.label }}<span v-if="t.count !== undefined" class="n">{{ t.count }}</span>
        </button>
      </div>
      <input v-model="keyword" class="input search" aria-label="搜索作品提示词，按回车查询" placeholder="搜索提示词，按回车查询" @keyup.enter="load(true)" />
    </div>

    <div v-if="loadError" class="load-feedback" role="alert">
      <div><b>作品暂时没有加载出来</b><p>{{ loadError }}</p></div>
      <button type="button" class="btn btn-sm" :disabled="loading" @click="load(true)">重新加载</button>
    </div>
    <div v-else-if="!jobs.length && loading" class="empty panel" role="status"><span class="spinner" aria-hidden="true"></span><p>正在加载作品记录…</p></div>
    <div v-else-if="!jobs.length" class="empty panel">
      <b>{{ tab ? '这个分类下还没有作品' : '还没有作品' }}</b>
      去「视频生成」写下第一个想法吧。
    </div>
    <div v-if="!loadError" class="grid" :aria-busy="loading">
      <JobCard v-for="job in jobs" :key="job.id" :job="job" @open="detail = job" @changed="load(true)" @removed="onRemoved" />
    </div>
    <div v-if="hasMore && !loadError" class="more">
      <button type="button" class="btn" :disabled="loading" @click="load(false)">{{ loading ? '加载中…' : '加载更多' }}</button>
    </div>

    <JobDetail :job="detail" @close="detail = null" />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { api } from '@/api';
import JobCard from '@/components/JobCard.vue';
import JobDetail from '@/components/JobDetail.vue';

const tab = ref('');
const keyword = ref('');
const jobs = ref([]);
const counts = ref({});
const loading = ref(true);
const loadError = ref('');
const hasMore = ref(false);
const detail = ref(null);
const PAGE = 30;

const tabs = computed(() => [
  { value: '', label: '全部', count: counts.value.total },
  { value: 'active', label: '进行中' },
  { value: 'succeeded', label: '已完成', count: counts.value.succeeded },
  { value: 'failed', label: '失败', count: counts.value.failed },
  { value: 'favorite', label: '收藏' },
  { value: 'published', label: '已发布' }
]);

const query = offset => {
  const params = new URLSearchParams({ limit: PAGE, offset, keyword: keyword.value.trim() });
  if (tab.value === 'favorite') params.set('favorite', 'true');
  else if (tab.value === 'published') params.set('published', 'true');
  else if (tab.value) params.set('status', tab.value);
  return `/api/jobs?${params}`;
};

const load = async (reset = true) => {
  loading.value = true;
  loadError.value = '';
  try {
    const res = await api.get(query(reset ? 0 : jobs.value.length));
    jobs.value = reset ? res.jobs : [...jobs.value, ...res.jobs];
    counts.value = res.counts;
    hasMore.value = res.jobs.length === PAGE;
  } catch (e) {
    loadError.value = e.message || '请稍后重试。';
  } finally {
    loading.value = false;
  }
};

const switchTab = value => {
  tab.value = value;
  load(true);
};

const onRemoved = id => {
  jobs.value = jobs.value.filter(j => j.id !== id);
};

let timer = null;
onMounted(() => {
  load(true);
  timer = setInterval(() => {
    if (jobs.value.some(j => j.status !== 'succeeded' && j.status !== 'failed')) load(true);
  }, 5000);
});
onBeforeUnmount(() => clearInterval(timer));
</script>

<style scoped>
.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 18px;
}

.n {
  margin-left: 4px;
  color: var(--text-3);
}

.search {
  width: 240px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(280px, 100%), 1fr));
  gap: 16px;
  align-items: start;
}

.more {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}

@media (max-width: 760px) {
  .search { width: 100%; }
  .toolbar { gap: 16px; }
}
</style>

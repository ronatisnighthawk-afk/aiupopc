<template>
  <div class="gallery page">
    <header class="creator-head">
      <div class="creator-copy">
        <p class="creator-kicker"><span aria-hidden="true"></span>从灵感到作品</p>
        <h1>开始你的下一件作品</h1>
        <p>用文字、图片或分镜描述想法，生成结果会保存在「我的作品」。</p>
      </div>
      <div class="creator-actions">
        <router-link to="/create" class="btn btn-primary">+ 新建视频</router-link>
        <router-link to="/storyboard" class="btn">分镜创作 →</router-link>
      </div>
    </header>

    <section class="feed" aria-labelledby="gallery-title" :aria-busy="loading">
      <div class="feed-head">
        <div><h2 id="gallery-title">灵感广场</h2><p>浏览社区公开作品，查看提示词或继续做同款。</p></div>
        <router-link to="/works" class="works-link">我的作品 →</router-link>
      </div>
      <div class="gallery-filters seg" aria-label="按创作方式筛选">
        <button v-for="t in tabs" :key="t.value" type="button" :class="{ on: tab === t.value }" :aria-pressed="tab === t.value" :disabled="loading" @click="switchTab(t.value)">{{ t.label }}</button>
      </div>

      <div v-if="loading && !jobs.length" class="empty gallery-empty" role="status"><span class="spinner" aria-hidden="true"></span><p>正在加载公开作品…</p></div>
      <div v-else-if="loadError && !jobs.length" class="load-feedback" role="status"><div><b>作品暂时没有加载出来</b><p>{{ loadError }}</p></div><button type="button" class="btn" @click="load(true)">重新加载</button></div>
      <div v-else-if="!jobs.length" class="empty gallery-empty">
        <svg class="empty-icon" viewBox="0 0 48 48" fill="none" stroke="currentColor" stroke-width="1.5" aria-hidden="true"><rect x="7" y="10" width="34" height="28" rx="4"/><path d="m20 18 11 6-11 6zM14 10v28M34 10v28"/></svg>
        <b>当前暂无公开作品</b><p>可以先创建自己的视频。已发布的作品会在这里供社区浏览。</p><router-link to="/create" class="works-link">开始视频创作 →</router-link>
      </div>
      <div v-if="loadError && jobs.length" class="load-feedback compact" role="status"><p>更多作品暂未加载：{{ loadError }}</p><button type="button" class="btn btn-sm" @click="load(false)">重试</button></div>
      <div class="masonry">
        <div v-for="job in jobs" :key="job.id" class="m-item"><JobCard :job="job" gallery @open="detail = job" /></div>
      </div>
      <div v-if="hasMore" class="more"><button type="button" class="btn" :disabled="loading" @click="load(false)">{{ loading ? '加载中…' : '加载更多' }}</button></div>
    </section>

    <JobDetail :job="detail" @close="detail = null" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { api } from '@/api';
import JobCard from '@/components/JobCard.vue';
import JobDetail from '@/components/JobDetail.vue';

const tabs = [
  { value: '', label: '全部' },
  { value: 't2v', label: '文生视频' },
  { value: 'i2v', label: '图生视频' },
  { value: 'flf', label: '首尾帧' },
  { value: 'ref', label: '全能参考' }
];

const tab = ref('');
const jobs = ref([]);
const loading = ref(true);
const loadError = ref('');
const hasMore = ref(false);
const detail = ref(null);
const PAGE = 24;

const load = async (reset = true) => {
  loading.value = true;
  loadError.value = '';
  if (reset) {
    jobs.value = [];
    hasMore.value = false;
  }
  try {
    const offset = reset ? 0 : jobs.value.length;
    const res = await api.get(`/api/gallery?limit=${PAGE}&offset=${offset}&mode=${tab.value}`);
    jobs.value = reset ? res.jobs : [...jobs.value, ...res.jobs];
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

onMounted(() => load(true));
</script>

<style scoped>
.gallery { max-width: 1720px; }
.creator-head { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 24px 32px; padding-bottom: 28px; border-bottom: 1px solid var(--line); }
.creator-copy { min-width: 0; }
.creator-kicker { display: flex; align-items: center; gap: 8px; margin: 0 0 10px; font-size: 11px; color: var(--text-2); }
.creator-kicker > span { width: 6px; height: 6px; border-radius: 50%; background: var(--brand-coral); }
.creator-head h1 { margin: 0; font-size: 28px; line-height: 1.4; letter-spacing: -.5px; font-weight: 600; }
.creator-copy > p:last-child { margin: 8px 0 0; color: var(--text-2); font-size: 13px; line-height: 1.8; }
.creator-actions { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; }
.feed { padding-top: 24px; }
.feed-head { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 12px 20px; }
.feed-head h2 { margin: 0; font-size: 18px; font-weight: 600; }
.feed-head p { margin: 5px 0 0; color: var(--text-3); font-size: 12px; }
.works-link { font-size: 12px; color: var(--brand); }
.works-link:hover { text-decoration: underline; text-underline-offset: 4px; }
.gallery-filters { margin: 20px 0 24px; }
.gallery-empty { padding-block: 56px; border-block: 1px solid var(--line); background: transparent; }
.gallery-empty p { margin: 0 0 18px; font-size: 13px; }
.gallery-empty .spinner + p { margin-top: 12px; }
.empty-icon { display: block; width: 48px; height: 48px; margin: 0 auto 18px; color: #8daba0; }
.masonry { columns: 4 260px; column-gap: 20px; }
.m-item { break-inside: avoid; margin-bottom: 20px; }
.more { display: flex; justify-content: center; margin-top: 24px; }
@media (max-width: 1100px) { .creator-head { align-items: flex-start; gap: 20px; } }
@media (max-width: 760px) { .creator-head { padding-bottom: 24px; gap: 18px; } .creator-head h1 { font-size: 24px; } .creator-actions { width: 100%; } .creator-actions .btn { flex: 1; } .feed { padding-top: 24px; } .gallery-filters { gap: 6px; margin-top: 18px; } .gallery-filters button { padding-inline: 10px; font-size: 12px; } .masonry { columns: auto; } .gallery-empty { padding: 40px 8px; } }
</style>

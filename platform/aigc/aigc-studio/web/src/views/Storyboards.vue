<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>分镜创作</h1>
        <p>从故事到分镜，再逐镜生成和合成成片。适合短剧、漫剧与产品故事片。</p>
      </div>
      <button type="button" class="btn btn-primary" :disabled="creating" @click="create">+ 新建分镜</button>
    </div>

    <h2 class="list-title">我的分镜项目</h2>
    <div v-if="loading && !projects.length" class="empty panel" role="status"><span class="spinner" aria-hidden="true"></span><p>正在加载分镜项目…</p></div>
    <div v-else-if="loadError" class="load-feedback" role="alert"><div><b>分镜项目暂时没有加载出来</b><p>{{ loadError }}</p></div><button type="button" class="btn btn-sm" :disabled="loading" @click="load">重新加载</button></div>
    <div v-else-if="!projects.length" class="empty panel">
      <b>还没有分镜项目</b>
      点击「新建分镜」，写下你的故事。
    </div>
    <div class="grid-cards">
      <router-link v-for="p in projects" :key="p.id" :to="`/storyboard/${p.id}`" class="proj panel">
        <div class="proj-cover">
          <video v-if="p.merged_url" :src="p.merged_url" muted preload="metadata"></video>
          <span v-if="p.merged_url" class="ai-mark" :title="p.aigc_label_title || '本内容由人工智能生成'">{{ p.aigc_label || 'AI 生成' }}</span>
          <svg v-else class="project-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" aria-hidden="true"><rect x="3" y="4" width="18" height="16" rx="2"/><path d="M3 10h18M9 4v16M15 4v16"/></svg>
        </div>
        <div class="proj-body">
          <b>{{ p.title || '未命名分镜' }}</b>
          <span class="muted">{{ p.shots }} 个镜头 · {{ p.merged_url ? '已合成' : '未合成' }} · {{ timeAgo(p.updated_at) }}</span>
        </div>
      </router-link>
    </div>
    <details class="flow-help">
      <summary>分镜创作怎么开始？</summary>
      <div class="steps">
        <div v-for="(s, i) in steps" :key="s.title" class="step">
          <span class="no">{{ i + 1 }}</span>
          <div><b>{{ s.title }}</b><em>{{ s.desc }}</em></div>
        </div>
      </div>
    </details>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { api } from '@/api';
import { timeAgo, toast } from '@/store';

const router = useRouter();
const projects = ref([]);
const loading = ref(true);
const loadError = ref('');
const creating = ref(false);

const steps = [
  { title: '写故事', desc: '几句话讲清人物、场景和情节' },
  { title: 'AI 拆分镜', desc: '自动生成每个镜头的提示词与时长' },
  { title: '逐镜生成', desc: '尾帧衔接，人物场景前后一致' },
  { title: '合成成片', desc: '一键拼接成完整视频并下载' }
];

const load = async () => {
  loading.value = true;
  loadError.value = '';
  try {
    projects.value = (await api.get('/api/projects')).projects;
  } catch (e) {
    loadError.value = e.message || '请稍后重试。';
  } finally {
    loading.value = false;
  }
};

const create = async () => {
  creating.value = true;
  try {
    const p = await api.post('/api/projects', { title: '未命名分镜', settings: { chain: true, audio: true } });
    router.push(`/storyboard/${p.id}`);
  } catch (e) {
    toast(e.message, 'error');
  } finally {
    creating.value = false;
  }
};

onMounted(load);
</script>

<style scoped>
.steps {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  padding-top: 20px;
}

.flow-help { margin-top: 28px; padding-top: 18px; border-top: 1px solid var(--line); }
.flow-help summary { width: fit-content; cursor: pointer; color: var(--text-2); font-size: 13px; }

.step {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 0;
}

.step > div { display: grid; gap: 4px; }
.step b { font-size: 13px; font-weight: 500; }

.no {
  width: 26px;
  height: 26px;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  margin-bottom: 6px;
  border-radius: 50%;
  font-size: 12px;
  font-weight: 700;
  background: var(--teal-soft);
  color: var(--brand-2);
}

.step em {
  font-size: 12px;
  font-style: normal;
  color: var(--text-3);
}

.list-title {
  margin: 0 0 14px;
  font-size: 17px;
}

.proj {
  overflow: hidden;
  transition: border-color 0.15s;
}

.proj:hover {
  border-color: var(--brand);
}

.proj-cover {
  position: relative;
  display: grid;
  place-items: center;
  aspect-ratio: 16 / 9;
  font-size: 36px;
  background: var(--panel-2);
  color: var(--text-3);
}

.project-icon { width: 40px; height: 40px; }

.proj-cover video {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.proj-body {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px;
}

.proj-body span {
  font-size: 12px;
}

@media (max-width: 760px) {
  .steps {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>

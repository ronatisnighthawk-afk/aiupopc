<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>分镜创作</h1>
        <p>把一个故事交给 AI 拆成分镜，逐镜生成，上一镜的尾帧自动衔接下一镜，最后一键合成成片。适合短剧、漫剧、产品故事片。</p>
      </div>
      <button type="button" class="btn btn-primary" :disabled="creating" @click="create">+ 新建分镜</button>
    </div>

    <div class="steps">
      <div v-for="(s, i) in steps" :key="s.title" class="step panel">
        <span class="no">{{ i + 1 }}</span>
        <b>{{ s.title }}</b>
        <em>{{ s.desc }}</em>
      </div>
    </div>

    <h2 class="list-title">我的分镜项目</h2>
    <div v-if="!projects.length && !loading" class="empty panel">
      <b>还没有分镜项目</b>
      点击「新建分镜」，写下你的故事。
    </div>
    <div class="grid-cards">
      <router-link v-for="p in projects" :key="p.id" :to="`/storyboard/${p.id}`" class="proj panel">
        <div class="proj-cover">
          <video v-if="p.merged_url" :src="p.merged_url" muted preload="metadata"></video>
          <span v-else>🎬</span>
        </div>
        <div class="proj-body">
          <b>{{ p.title || '未命名分镜' }}</b>
          <span class="muted">{{ p.shots }} 个镜头 · {{ p.merged_url ? '已合成' : '未合成' }} · {{ timeAgo(p.updated_at) }}</span>
        </div>
      </router-link>
    </div>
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
const creating = ref(false);

const steps = [
  { title: '写故事', desc: '几句话讲清人物、场景和情节' },
  { title: 'AI 拆分镜', desc: '自动生成每个镜头的提示词与时长' },
  { title: '逐镜生成', desc: '尾帧衔接，人物场景前后一致' },
  { title: '合成成片', desc: '一键拼接成完整视频并下载' }
];

const load = async () => {
  try {
    projects.value = (await api.get('/api/projects')).projects;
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
  margin-bottom: 28px;
}

.step {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 16px;
}

.no {
  width: 26px;
  height: 26px;
  display: grid;
  place-items: center;
  margin-bottom: 6px;
  border-radius: 50%;
  font-size: 12px;
  font-weight: 700;
  background: var(--brand-grad);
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
  display: grid;
  place-items: center;
  aspect-ratio: 16 / 9;
  font-size: 36px;
  background: #07080c;
}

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

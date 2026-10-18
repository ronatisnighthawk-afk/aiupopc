<template>
  <div class="gallery">
    <section class="hero">
      <div class="hero-glow"></div>
      <div class="hero-inner">
        <span class="kicker">AIupOPC · AIGC 创作平台</span>
        <h1>一句话出片，<span>一个人就是一个制片团队</span></h1>
        <p>文生视频、图生视频、首尾帧、全能参考与分镜创作，Seedance 系列视频模型一站可用，原生音画同步。{{ copy.perk }}。</p>
        <div class="hero-actions">
          <router-link to="/create" class="btn btn-primary btn-lg">开始创作</router-link>
          <router-link to="/storyboard" class="btn btn-lg">分镜创作 · 一键成片</router-link>
        </div>
      </div>
      <div class="features">
        <router-link v-for="f in features" :key="f.title" :to="f.to" class="feature">
          <span class="f-icon">{{ f.icon }}</span>
          <b>{{ f.title }}</b>
          <em>{{ f.desc }}</em>
        </router-link>
      </div>
    </section>

    <section class="feed">
      <div class="feed-head">
        <h2>灵感广场</h2>
        <div class="seg">
          <button v-for="t in tabs" :key="t.value" type="button" :class="{ on: tab === t.value }" @click="switchTab(t.value)">
            {{ t.label }}
          </button>
        </div>
      </div>

      <div v-if="!jobs.length && !loading" class="empty panel">
        <b>灵感广场刚刚开张</b>
        在「我的作品」里把满意的作品点「发布」，就会出现在这里，供大家欣赏和「做同款」。
      </div>
      <div class="masonry">
        <div v-for="job in jobs" :key="job.id" class="m-item">
          <JobCard :job="job" gallery @open="detail = job" />
        </div>
      </div>
      <div v-if="hasMore" class="more">
        <button type="button" class="btn" :disabled="loading" @click="load(false)">{{ loading ? '加载中…' : '加载更多' }}</button>
      </div>
    </section>

    <JobDetail :job="detail" @close="detail = null" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { api } from '@/api';
import JobCard from '@/components/JobCard.vue';
import JobDetail from '@/components/JobDetail.vue';
import { copy } from '@/store';

const features = [
  { icon: '✍️', title: '文生视频', desc: '一句话描述，直接出片', to: '/create' },
  { icon: '🖼️', title: '图生视频', desc: '让商品图、海报动起来', to: '/create' },
  { icon: '🎞️', title: '首尾帧', desc: '指定开头和结尾，精准转场', to: '/create' },
  { icon: '🧩', title: '全能参考', desc: '人物、服装、动作、配乐都能参考', to: '/create' },
  { icon: '🎬', title: '分镜创作', desc: '故事一键拆分镜，尾帧衔接合成成片', to: '/storyboard' },
  { icon: '🔁', title: '尾帧续写', desc: '接着上一段继续拍，长视频不跳戏', to: '/works' }
];

const tabs = [
  { value: '', label: '全部' },
  { value: 't2v', label: '文生视频' },
  { value: 'i2v', label: '图生视频' },
  { value: 'flf', label: '首尾帧' },
  { value: 'ref', label: '全能参考' }
];

const tab = ref('');
const jobs = ref([]);
const loading = ref(false);
const hasMore = ref(false);
const detail = ref(null);
const PAGE = 24;

const load = async (reset = true) => {
  loading.value = true;
  try {
    const offset = reset ? 0 : jobs.value.length;
    const res = await api.get(`/api/gallery?limit=${PAGE}&offset=${offset}&mode=${tab.value}`);
    jobs.value = reset ? res.jobs : [...jobs.value, ...res.jobs];
    hasMore.value = res.jobs.length === PAGE;
  } catch {
    // 忽略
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
.hero {
  position: relative;
  overflow: hidden;
  padding: 56px 40px 32px;
  border-bottom: 1px solid var(--line);
}

.hero-glow {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(700px 320px at 15% 0%, rgba(79, 140, 255, 0.28), transparent 70%),
    radial-gradient(600px 300px at 90% 20%, rgba(31, 209, 178, 0.18), transparent 70%);
  pointer-events: none;
}

.hero-inner {
  position: relative;
  max-width: 860px;
}

.kicker {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 999px;
  font-size: 12px;
  color: #b9cdf6;
  border: 1px solid rgba(79, 140, 255, 0.35);
  background: rgba(79, 140, 255, 0.1);
}

.hero h1 {
  margin: 18px 0 12px;
  font-size: clamp(28px, 3.4vw, 44px);
  line-height: 1.25;
  letter-spacing: 1px;
}

.hero h1 span {
  background: var(--brand-grad);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.hero p {
  max-width: 700px;
  margin: 0 0 26px;
  font-size: 15px;
  line-height: 1.9;
  color: var(--text-2);
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.features {
  position: relative;
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
  margin-top: 36px;
}

.feature {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px;
  border-radius: 12px;
  border: 1px solid var(--line);
  background: rgba(21, 25, 34, 0.75);
  transition: border-color 0.15s, transform 0.15s;
}

.feature:hover {
  border-color: var(--brand);
  transform: translateY(-2px);
}

.f-icon {
  font-size: 22px;
}

.feature b {
  font-size: 14px;
}

.feature em {
  font-size: 12px;
  font-style: normal;
  color: var(--text-3);
  line-height: 1.5;
}

.feed {
  padding: 28px 40px 48px;
}

.feed-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.feed-head h2 {
  margin: 0;
  font-size: 20px;
}

.masonry {
  columns: 4 280px;
  column-gap: 16px;
}

.m-item {
  break-inside: avoid;
  margin-bottom: 16px;
}

.more {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}

@media (max-width: 1200px) {
  .features {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .hero,
  .feed {
    padding-left: 14px;
    padding-right: 14px;
  }

  .features {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .feed-head {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>

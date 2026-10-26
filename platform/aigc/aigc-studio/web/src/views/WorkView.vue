<template>
  <div class="page work-view">
    <div v-if="loading" class="empty panel" role="status"><span class="spinner" aria-hidden="true"></span><p>正在加载作品…</p></div>
    <div v-else-if="error" class="empty panel">
      <b>作品不存在或已下架</b>
      <p>{{ error }}</p>
      <router-link to="/" class="btn">去灵感广场</router-link>
    </div>
    <article v-else-if="job" class="work panel">
      <div class="player">
        <video v-if="job.video_url" :src="job.video_url" :poster="job.poster_url || undefined" controls playsinline preload="metadata"></video>
        <!-- 《人工智能生成合成内容标识办法》：在内容周边添加显著的提示标识 -->
        <span class="ai-mark" title="本内容由人工智能生成">AI 生成</span>
      </div>
      <div class="info">
        <div class="meta">
          <span class="tag ai-tag">AI 生成</span>
          <span class="tag">{{ job.mode_label }}</span>
          <span class="tag">{{ job.model_label }}</span>
          <span v-if="job.duration" class="tag">{{ Math.round(job.duration) }} 秒</span>
        </div>
        <p class="author">作者：{{ job.author || '社区成员' }}</p>
        <label class="label">提示词</label>
        <p class="prompt">{{ job.prompt || '（无提示词）' }}</p>
        <p class="note">本作品由 AIupOPC AIGC 创作平台使用 AI 生成，已通过平台审核。</p>
        <div class="acts">
          <router-link :to="`/create?from=${job.id}&gallery=1`" class="btn btn-primary">做同款</router-link>
          <router-link to="/" class="btn">去灵感广场</router-link>
          <a v-if="state.portalUrl" :href="state.portalUrl" class="btn btn-ghost">{{ copy.back }}</a>
        </div>
      </div>
    </article>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import { api } from '@/api';
import { copy, state } from '@/store';

const route = useRoute();
const job = ref(null);
const loading = ref(true);
const error = ref('');

onMounted(async () => {
  try {
    job.value = await api.get(`/api/gallery/${encodeURIComponent(route.params.id)}`);
    document.title = `${(job.value.prompt || 'AI 视频作品').slice(0, 20)} · AIupOPC AIGC 创作平台`;
  } catch (e) {
    error.value = e.message || '';
  } finally {
    loading.value = false;
  }
});
</script>

<style scoped>
.work-view { max-width: 1180px; }
.empty { display: grid; justify-items: center; gap: 10px; padding: 48px 16px; text-align: center; color: var(--text-3); }
.work { display: grid; grid-template-columns: minmax(0, 1fr) 340px; overflow: hidden; }
.player { position: relative; display: grid; place-items: center; min-height: 260px; background: var(--media-bg); }
.player video { display: block; width: 100%; max-height: 78vh; }
.ai-mark { position: absolute; top: 10px; left: 10px; padding: 2px 8px; border-radius: 6px; font-size: 12px; color: #fff; background: rgba(0, 0, 0, .55); border: 1px solid rgba(255, 255, 255, .25); pointer-events: none; }
.info { display: flex; flex-direction: column; gap: 10px; padding: 18px; min-width: 0; }
.meta { display: flex; flex-wrap: wrap; gap: 6px; }
.ai-tag { color: var(--brand-2); background: var(--teal-soft); }
.author { margin: 0; font-size: 13px; color: var(--text-2); }
.prompt { margin: 0; font-size: 13px; line-height: 1.8; white-space: pre-wrap; color: var(--text-2); overflow-wrap: anywhere; }
.note { margin: 0; font-size: 12px; color: var(--text-3); }
.acts { display: flex; flex-wrap: wrap; gap: 8px; margin-top: auto; padding-top: 8px; }
@media (max-width: 860px) {
  .work { grid-template-columns: minmax(0, 1fr); }
  .player video { max-height: 56vh; }
}
</style>

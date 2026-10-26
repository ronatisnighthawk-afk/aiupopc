<template>
  <div v-loading="loading" class="works">
    <div class="wk-head">
      <p>在 AIGC 创作平台生成的作品都在这里。作品默认只有自己能看到；在 AIGC「我的作品」里点「发布」，可以发布到园区作品展厅或校园作品广场，审核通过后公开。</p>
      <router-link to="/sso?target=studio" class="el-button el-button--primary">去 AIGC 创作 ↗</router-link>
    </div>
    <p v-if="error" class="wk-error" role="alert">{{ error }}</p>
    <div v-if="works.length" class="wk-grid">
      <article v-for="item in works" :key="item.id" class="wk-card">
        <div class="wk-cover">
          <img v-if="item.poster_url" :src="item.poster_url" alt="" loading="lazy" />
          <span v-else class="wk-cover-empty">{{ statusText(item) }}</span>
          <span v-if="item.status === 'succeeded'" class="wk-ai" title="本内容由人工智能生成">AI 生成</span>
          <span v-if="item.duration" class="wk-dur">{{ Math.round(item.duration) }}s</span>
        </div>
        <div class="wk-body">
          <div class="wk-meta">
            <span>{{ item.mode_label }}</span>
            <span class="muted">{{ when(item.created_at) }}</span>
          </div>
          <p class="wk-prompt" :title="item.prompt">{{ item.prompt || '（无提示词）' }}</p>
          <div class="wk-pub">
            <el-tag size="small" :type="publishState(item).type" effect="light">{{ publishState(item).label }}</el-tag>
            <a v-if="item.page_url" :href="item.page_url" target="_blank" rel="noopener" class="wk-link">作品页 ↗</a>
          </div>
          <p v-if="item.review_status === 'rejected' && item.review_note" class="wk-note">未通过：{{ item.review_note }}</p>
        </div>
      </article>
    </div>
    <el-empty v-else-if="!loading && !error" :image-size="72" description="还没有 AIGC 作品">
      <router-link to="/sso?target=studio" class="wk-start">开始第一件作品 →</router-link>
    </el-empty>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { type AigcWorkItem, listMyAigcWorks } from '../api';

type TagType = 'primary' | 'success' | 'info' | 'warning' | 'danger';

const loading = ref(true);
const works = ref<AigcWorkItem[]>([]);
const error = ref('');

const TARGETS: Record<string, string> = { park: '园区作品展厅', edu: '校园作品广场' };

const statusText = (item: AigcWorkItem) =>
  item.status === 'failed' ? '生成失败' : item.status === 'succeeded' ? '已完成' : item.status === 'running' ? '生成中' : '排队中';

/** 发布状态：私有 / 审核中 / 已公开（到哪个展厅） / 未通过 */
const publishState = (item: AigcWorkItem): { label: string; type: TagType } => {
  if (item.status !== 'succeeded') {
    return { label: statusText(item), type: item.status === 'failed' ? 'danger' : 'info' };
  }
  const where = TARGETS[item.publish_target || ''] || '灵感广场';
  if (item.published && item.review_status === 'pending') {
    return { label: `${where} · 审核中`, type: 'warning' };
  }
  if (item.published && item.review_status === 'approved') {
    return { label: `已公开 · ${where}`, type: 'success' };
  }
  if (item.review_status === 'rejected') {
    return { label: '未通过审核', type: 'danger' };
  }
  return { label: '仅自己可见', type: 'info' };
};

const when = (ts: number) => {
  const d = new Date(ts * 1000);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
};

onMounted(async () => {
  try {
    works.value = (await listMyAigcWorks()).data?.works || [];
  } catch (e: any) {
    error.value = e?.message || 'AIGC 创作平台暂时无法访问，请稍后再试';
  } finally {
    loading.value = false;
  }
});
</script>

<style scoped>
.works { min-height: 160px; min-width: 0; }
.wk-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; margin-bottom: 18px; }
.wk-head p { margin: 0; font-size: 13px; line-height: 1.8; color: var(--portal-text-2); }
.wk-head .el-button { flex-shrink: 0; text-decoration: none; }
.wk-error { margin: 0 0 12px; font-size: 13px; color: var(--danger); }
.wk-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(min(100%, 220px), 1fr)); gap: 14px; }
.wk-card { overflow: hidden; border: 1px solid var(--portal-border); border-radius: 8px; background: #fff; min-width: 0; }
.wk-cover { position: relative; aspect-ratio: 16 / 9; display: grid; place-items: center; background: #1f2d3a; }
.wk-cover img { width: 100%; height: 100%; object-fit: cover; display: block; }
.wk-cover-empty { font-size: 13px; color: rgba(255, 255, 255, .75); }
/* 《人工智能生成合成内容标识办法》：在内容周边添加显著的提示标识 */
.wk-ai { position: absolute; top: 8px; left: 8px; padding: 2px 7px; border-radius: 6px; font-size: 11px; color: #fff; background: rgba(0, 0, 0, .55); border: 1px solid rgba(255, 255, 255, .25); }
.wk-dur { position: absolute; right: 8px; bottom: 8px; padding: 2px 7px; border-radius: 6px; font-size: 11px; color: #fff; background: rgba(0, 0, 0, .6); }
.wk-body { display: grid; gap: 8px; padding: 12px 14px 14px; }
.wk-meta { display: flex; justify-content: space-between; gap: 8px; font-size: 12px; }
.wk-prompt { margin: 0; font-size: 13px; line-height: 1.6; color: var(--portal-text-2); display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; overflow-wrap: anywhere; }
.wk-pub { display: flex; align-items: center; flex-wrap: wrap; gap: 8px; }
.wk-link, .wk-start { font-size: 13px; color: var(--primary); }
.wk-note { margin: 0; font-size: 12px; color: var(--danger); overflow-wrap: anywhere; }
@media (max-width: 640px) {
  .wk-head { flex-direction: column; }
}
</style>

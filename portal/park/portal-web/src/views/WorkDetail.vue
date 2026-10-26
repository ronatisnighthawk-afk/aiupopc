<template>
  <div class="container detail-page">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/works' }">作品展厅</el-breadcrumb-item>
      <el-breadcrumb-item>作品详情</el-breadcrumb-item>
    </el-breadcrumb>

    <div v-loading="loading" class="work-detail">
      <template v-if="work">
        <div class="card work-main">
          <!-- AIGC 创作平台同步来的作品直接播放（视频本身带「AI 生成」水印和隐式标识） -->
          <div v-if="work.mediaUrl" class="work-player">
            <video :src="work.mediaUrl" :poster="work.coverUrl || undefined" controls playsinline preload="metadata"></video>
            <span class="work-ai" title="本内容由人工智能生成">AI 生成</span>
          </div>
          <WorkCover v-else :title="work.title" :work-type="work.workType" :track="work.track" :cover="work.coverUrl" :ai="work.source === 'aigc'" large />
          <div class="work-content">
            <div class="work-tags">
              <span v-if="work.source === 'aigc'" class="tag tag--ai">AI 生成</span>
              <span class="tag">{{ labelOf(workTypes, work.workType) }}</span>
              <span v-if="work.track" class="tag tag--blue">{{ labelOf(trackOptions, work.track) }}</span>
              <span v-for="tag in splitTags(work.tags || '')" :key="tag" class="mini-tag">{{ tag }}</span>
            </div>
            <h1>{{ work.title }}</h1>
            <p class="work-desc">{{ work.description }}</p>
            <div class="work-actions">
              <a :href="work.linkUrl" target="_blank" rel="noopener noreferrer nofollow" class="el-button el-button--primary el-button--large">
                打开作品 ↗
              </a>
              <span class="muted">{{ (work.viewCount || 0) + 1 }} 次浏览 · {{ formatDate(work.createTime) }} 提交</span>
            </div>
            <p class="muted link-note">
              {{ work.source === 'aigc' ? '作品由 AIupOPC AIGC 创作平台使用 AI 生成，已通过平台审核；「打开作品」进入 AIGC 作品页。' : '作品链接由作者提供，打开后会离开本站。' }}
            </p>
          </div>
        </div>

        <router-link :to="`/u/${work.createBy}`" class="card author-card">
          <span class="author-avatar">{{ initialOf(work.authorName) }}</span>
          <span class="author-text">
            <b>
              {{ work.authorName }}
              <el-tag v-if="work.authorVerified" type="success" size="small" effect="light">已入驻 OPC</el-tag>
            </b>
            <small>看 TA 的主页和更多作品 →</small>
          </span>
        </router-link>
      </template>
      <el-empty v-else-if="!loading" description="作品不存在或已下架">
        <el-button @click="router.push('/works')">回作品展厅</el-button>
      </el-empty>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { getWork, type WorkItem } from '@/api/portal';
import WorkCover from '@/components/WorkCover.vue';
import { labelOf, splitTags, trackOptions, workTypes } from '@/constants/dicts';
import { formatDate, initialOf } from '@/utils/format';

const route = useRoute();
const router = useRouter();
const loading = ref(true);
const work = ref<WorkItem | null>(null);

const load = async (id: string) => {
  loading.value = true;
  work.value = null;
  try {
    const res = await getWork(id);
    work.value = res.data;
  } catch {
    // 不存在或已下架，显示空状态
  } finally {
    loading.value = false;
  }
};

watch(
  () => route.params.id as string,
  id => id && load(id),
  { immediate: true }
);
</script>

<style scoped>
.work-detail {
  display: grid;
  gap: 20px;
  min-height: 300px;
}

.work-main {
  overflow: hidden;
  padding: 0;
}

.work-content {
  padding: 24px 28px 26px;
}

.work-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.work-content h1 {
  margin: 14px 0 12px;
  font-size: 26px;
}

.work-desc {
  margin: 0 0 22px;
  line-height: 1.9;
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--portal-text-2);
}

.work-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16px;
  font-size: 13px;
}

.work-actions .el-button {
  text-decoration: none;
}

.link-note {
  margin: 12px 0 0;
  font-size: 12px;
}

.author-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 22px;
}

.author-avatar {
  width: 46px;
  height: 46px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 50%;
  font-size: 18px;
  font-weight: 600;
  color: #fff;
  background: var(--brand-teal);
}

.author-text {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.author-text b {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
}

.author-text small {
  font-size: 13px;
  color: var(--c-primary);
}

@media (max-width: 600px) {
  .work-content {
    padding: 20px 18px;
  }

  .work-content h1 {
    font-size: 22px;
  }
}

.work-detail { grid-template-columns: minmax(0, 1fr) 300px; align-items: start; } .author-card { min-width: 0; } .author-text { min-width: 0; } .author-text b { flex-wrap: wrap; } @media (max-width: 900px) { .work-detail { grid-template-columns: minmax(0, 1fr); } }
.work-player { position: relative; background: #000; }
.work-player video { display: block; width: 100%; max-height: 70vh; }
.work-ai { position: absolute; top: 12px; left: 12px; padding: 2px 8px; border-radius: 6px; font-size: 12px; color: #fff; background: rgba(0, 0, 0, .55); border: 1px solid rgba(255, 255, 255, .3); pointer-events: none; }
.tag--ai { color: #0b7f78; background: #e3f4f1; }
</style>

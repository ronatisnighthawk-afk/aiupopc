<template>
  <div class="container detail-page">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/news' }">政策资讯</el-breadcrumb-item>
      <el-breadcrumb-item>正文</el-breadcrumb-item>
    </el-breadcrumb>

    <article v-loading="loading" class="card article">
      <template v-if="news">
        <h1>{{ news.title }}</h1>
        <div class="muted article-meta">
          <span class="tag">{{ labelOf(newsCategories, news.category) || '资讯' }}</span>
          <span>{{ news.publishTime }}</span>
          <span v-if="news.source">来源：{{ news.source }}</span>
          <span>{{ (news.viewCount || 0) + 1 }} 次浏览</span>
        </div>
        <p v-if="news.summary" class="article-summary">{{ news.summary }}</p>
        <div class="article-content" v-html="safeContent"></div>
      </template>
      <el-empty v-else-if="!loading" description="资讯不存在或已下架" />
    </article>
  </div>
</template>

<script setup lang="ts">
import DOMPurify from 'dompurify';
import { computed, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { getNews, type NewsItem } from '@/api/portal';
import { labelOf, newsCategories } from '@/constants/dicts';

const route = useRoute();
const loading = ref(true);
const news = ref<NewsItem | null>(null);

const safeContent = computed(() => DOMPurify.sanitize(news.value?.content || ''));

const load = async () => {
  loading.value = true;
  try {
    const res = await getNews(String(route.params.id));
    news.value = res.data;
  } catch {
    news.value = null;
  } finally {
    loading.value = false;
  }
};

watch(() => route.params.id, load, { immediate: true });
</script>

<style scoped>
.detail-page {
  max-width: 900px;
  padding-top: 28px;
  padding-bottom: 56px;
}

.crumb {
  margin-bottom: 18px;
}

.article {
  min-height: 320px;
  padding: 36px 44px 44px;
}

.article:hover {
  box-shadow: none;
}

.article h1 {
  margin: 0 0 14px;
  font-size: 28px;
  line-height: 1.4;
}

.article-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16px;
  padding-bottom: 20px;
  border-bottom: 1px solid var(--portal-border);
  font-size: 13px;
}

.article-summary {
  margin: 20px 0 0;
  padding: 14px 18px;
  border-radius: 10px;
  background: var(--c-soft);
  color: var(--portal-text-2);
  line-height: 1.8;
}

.article-content {
  margin-top: 20px;
  font-size: 16px;
  line-height: 1.9;
  color: var(--portal-text);
  word-break: break-word;
}

.article-content :deep(img) {
  max-width: 100%;
  border-radius: 8px;
}

@media (max-width: 640px) {
  .article {
    padding: 24px 20px;
  }
}

.article-content :deep(a) { color: var(--primary); text-decoration: underline; text-underline-offset: 3px; } .article-content :deep(table) { display: block; max-width: 100%; overflow-x: auto; } @media (max-width: 640px) { .article-action { flex-direction: column; align-items: flex-start; padding: 20px; } }
</style>

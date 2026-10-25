<template>
  <div class="container detail-page">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: channel.path }">{{ channel.label }}</el-breadcrumb-item>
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
        <div v-if="action" class="article-action">
          <div>
            <b>{{ action.title }}</b>
            <span class="muted">{{ action.desc }}</span>
          </div>
          <el-button type="primary" size="large" @click="openApply">{{ action.button }}</el-button>
        </div>
      </template>
      <el-empty v-else-if="!loading" description="资讯不存在或已下架" />
    </article>

    <ServiceApplyDialog
      v-if="action && news"
      v-model="applyVisible"
      :coop-type="action.coopType"
      :title="action.button"
      :tip="`${action.title}：${news.title}`"
      :preset-content="`${action.prefix}：${news.title}\n`"
      :content-label="action.contentLabel"
      :placeholder="action.placeholder"
    />
  </div>
</template>

<script setup lang="ts">
import DOMPurify from 'dompurify';
import { computed, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { getNews, type NewsItem } from '@/api/portal';
import ServiceApplyDialog from '@/components/ServiceApplyDialog.vue';
import { useLoginGate } from '@/composables/useLoginGate';
import { labelOf, newsCategories } from '@/constants/dicts';

const route = useRoute();
const loading = ref(true);
const news = ref<NewsItem | null>(null);

const safeContent = computed(() => DOMPurify.sanitize(news.value?.content || ''));

const requireLogin = useLoginGate();
const applyVisible = ref(false);

/** 面包屑回到对应频道 */
const channels: Record<string, { path: string; label: string }> = {
  '1': { path: '/notices', label: '通知公告' },
  '2': { path: '/policy', label: '政策服务' },
  '3': { path: '/news', label: '资讯中心' },
  '4': { path: '/activities', label: '活动培训' },
  '5': { path: '/cases', label: '成果案例' },
  '6': { path: '/notices', label: '通知公告' }
};
const channel = computed(() => channels[news.value?.category || ''] || { path: '/news', label: '资讯中心' });

/** 活动可以报名，政策可以申请申报辅导 */
const action = computed(() => {
  switch (news.value?.category) {
    case '4':
      return {
        coopType: '20',
        title: '活动报名',
        desc: '提交后运营人员会与你确认参会信息',
        button: '我要报名',
        prefix: '报名活动',
        contentLabel: '报名信息',
        placeholder: '参会人数、所属主体、希望交流的问题等'
      };
    case '2':
      return {
        coopType: '19',
        title: '政策申报辅导',
        desc: '看不懂、不会报？运营人员帮你对照条件、准备材料',
        button: '申请申报辅导',
        prefix: '咨询政策',
        contentLabel: '你的情况',
        placeholder: '主体类型、成立时间、想申报的事项等'
      };
    default:
      return null;
  }
});

const openApply = () => {
  if (requireLogin('请先登录后再提交')) {
    applyVisible.value = true;
  }
};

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

.article-action {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-top: 32px;
  padding: 20px 24px;
  border-radius: 8px;
  background: var(--surface-subtle);
  border: 1px solid var(--portal-border);
}

.article-action div {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.article-action b {
  font-size: 16px;
}

.article-action .muted {
  font-size: 13px;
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

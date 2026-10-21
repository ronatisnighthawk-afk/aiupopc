<template>
  <div>
    <PageHero kicker="政策 · 公告 · 活动 · 案例" title="资讯中心" desc="OPC 与小微创业扶持政策解读、平台通知、活动培训与成果案例。" />

    <div class="container news-page">
      <div class="filter-bar">
        <div class="filter-row">
          <span class="filter-label">分类</span>
          <span class="chip" :class="{ active: !category }" @click="changeCategory('')">全部</span>
          <span
            v-for="item in newsCategories"
            :key="item.value"
            class="chip"
            :class="{ active: category === item.value }"
            @click="changeCategory(item.value)"
          >
            {{ item.label }}
          </span>
        </div>
      </div>

      <div v-loading="loading" class="list-area">
        <router-link v-for="item in list" :key="item.newsId" :to="`/news/${item.newsId}`" class="card news-row">
          <img v-if="item.cover" :src="item.cover" class="news-cover" alt="" />
          <div class="news-main">
            <div class="news-row-head">
              <span v-if="item.isTop === 'Y'" class="top-flag">置顶</span>
              <span class="tag">{{ labelOf(newsCategories, item.category) || '资讯' }}</span>
              <h3>{{ item.title }}</h3>
            </div>
            <p>{{ item.summary }}</p>
            <div class="muted news-foot">
              <span>{{ formatDate(item.publishTime) }}</span>
              <span v-if="item.source">{{ item.source }}</span>
              <span>{{ item.viewCount || 0 }} 次浏览</span>
            </div>
          </div>
        </router-link>
        <el-empty v-if="!loading && !list.length" description="暂无资讯" />
        <div v-if="total > pageSize" class="pager">
          <el-pagination
            v-model:current-page="pageNum"
            :page-size="pageSize"
            :total="total"
            layout="prev, pager, next"
            background
            @current-change="load"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { listNews, type NewsItem } from '@/api/portal';
import PageHero from '@/components/PageHero.vue';
import { labelOf, newsCategories } from '@/constants/dicts';
import { formatDate } from '@/utils/format';

const loading = ref(true);
const list = ref<NewsItem[]>([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = 10;
const category = ref('');

const load = async () => {
  loading.value = true;
  try {
    const res = await listNews({ category: category.value, pageNum: pageNum.value, pageSize });
    list.value = res.data.rows || [];
    total.value = res.data.total || 0;
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    loading.value = false;
  }
};

const changeCategory = (value: string) => {
  category.value = value;
  pageNum.value = 1;
  load();
};

onMounted(load);
</script>

<style scoped>
.news-row {
  display: flex;
  gap: 20px;
  padding: 20px 24px;
  margin-bottom: 14px;
}

.news-cover {
  width: 200px;
  height: 120px;
  border-radius: 10px;
  object-fit: cover;
  flex-shrink: 0;
}

.news-main {
  flex: 1;
  min-width: 0;
}

.news-row-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.news-row-head h3 {
  margin: 0;
  font-size: 18px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.news-row:hover h3 {
  color: var(--el-color-primary);
}

.top-flag {
  padding: 1px 6px;
  border-radius: 4px;
  font-size: 12px;
  color: #fff;
  background: var(--danger);
  flex-shrink: 0;
}

.news-main p {
  margin: 10px 0;
  font-size: 14px;
  line-height: 1.7;
  color: var(--portal-text-2);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.news-foot {
  display: flex;
  gap: 16px;
  font-size: 13px;
}

@media (max-width: 640px) {
  .news-row {
    flex-direction: column;
  }

  .news-cover {
    width: 100%;
    height: 160px;
  }
}
</style>

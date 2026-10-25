<template>
  <div>
    <PageHero
      kicker="作品，是最好的自我介绍"
      title="作品广场"
      desc="看看公开的创作，整理自己的作品。标题与标签中的样例标识会原样保留；文字封面取自作品标题。"
    >
      <el-button size="large" class="hero-btn" @click="goSubmit">提交我的作品</el-button>
    </PageHero>

    <div class="container">
      <div class="filter-bar">
        <div class="filter-row">
          <span class="filter-label">赛道</span>
          <span class="chip" :class="{ active: !filters.track }" @click="setFilter('track', '')">全部</span>
          <span
            v-for="item in studentTracks"
            :key="item.value"
            class="chip"
            :class="{ active: filters.track === item.value }"
            @click="setFilter('track', item.value)"
          >
            {{ item.label }}
          </span>
        </div>
        <div class="filter-row">
          <span class="filter-label">类型</span>
          <span class="chip" :class="{ active: !filters.workType }" @click="setFilter('workType', '')">全部</span>
          <span
            v-for="item in workTypes"
            :key="item.value"
            class="chip"
            :class="{ active: filters.workType === item.value }"
            @click="setFilter('workType', item.value)"
          >
            {{ item.label }}
          </span>
          <span class="muted result-count">共 {{ total }} 件作品</span>
        </div>
      </div>

      <div v-loading="loading" class="list-area">
        <div v-if="list.length" class="works-grid">
          <WorkCard v-for="item in list" :key="item.workId" :work="item" />
        </div>
        <div v-else-if="!loading" class="card empty-card">
          <el-empty :description="filters.track || filters.workType ? '这个分类下还没有作品' : '作品广场刚刚开张，还没有作品'">
            <el-button type="primary" @click="goSubmit">提交第一件作品</el-button>
          </el-empty>
        </div>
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
import { onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { listWorks, type WorkItem } from '@/api/portal';
import PageHero from '@/components/PageHero.vue';
import WorkCard from '@/components/WorkCard.vue';
import { useLoginGate } from '@/composables/useLoginGate';
import { studentTracks, workTypes } from '@/constants/dicts';

const router = useRouter();
const requireLogin = useLoginGate();

const loading = ref(true);
const list = ref<WorkItem[]>([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = 12;
const filters = reactive({ track: '', workType: '' });

const load = async () => {
  loading.value = true;
  try {
    const res = await listWorks({ ...filters, pageNum: pageNum.value, pageSize });
    list.value = res.data.rows || [];
    total.value = res.data.total || 0;
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    loading.value = false;
  }
};

const setFilter = (key: 'track' | 'workType', value: string) => {
  filters[key] = value;
  pageNum.value = 1;
  load();
};

const goSubmit = () => {
  if (requireLogin('请先登录后再提交作品')) {
    router.push('/portfolio');
  }
};

onMounted(load);
</script>

<style scoped>
.hero-btn { margin-top: 24px; color: #fff; border: 1px solid var(--primary); background: var(--primary); font-weight: 500; }

.works-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(300px, 100%), 1fr));
  gap: 32px 28px;
}

.empty-card {
  padding: 32px 16px;
}
</style>

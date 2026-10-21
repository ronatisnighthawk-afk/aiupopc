<template>
  <div>
    <PageHero
      kicker="从一个项目开始，找到下一步"
      title="供需大厅"
      desc="按类型和方向找到适合你的项目。看清需求，再带上方案、报价思路与作品报名承接。"
    >
      <el-button size="large" class="hero-publish" @click="openPublish">发布需求</el-button>
    </PageHero>

    <div class="container">
      <div class="filter-bar">
        <div class="filter-row">
          <span class="filter-label">类型</span>
          <button type="button" class="chip" :aria-pressed="!filters.jobType" :class="{ active: !filters.jobType }" @click="setFilter('jobType', '')">全部</button>
          <button
            v-for="item in jobTypes"
            :key="item.value"
            class="chip"
            type="button"
            :aria-pressed="filters.jobType === item.value"
            :class="{ active: filters.jobType === item.value }"
            @click="setFilter('jobType', item.value)"
          >
            {{ item.label }}
          </button>
        </div>
        <div class="filter-row">
          <span class="filter-label">方向</span>
          <button type="button" class="chip" :aria-pressed="!filters.track" :class="{ active: !filters.track }" @click="setFilter('track', '')">全部</button>
          <button
            v-for="item in trackOptions"
            :key="item.value"
            class="chip"
            type="button"
            :aria-pressed="filters.track === item.value"
            :class="{ active: filters.track === item.value }"
            @click="setFilter('track', item.value)"
          >
            {{ item.label }}
          </button>
        </div>
        <div class="filter-row">
          <span class="filter-label">搜索</span>
          <el-input
            v-model="filters.keyword"
            placeholder="需求名称、发布方或关键字"
            aria-label="搜索需求名称、发布方或关键字"
            clearable
            class="search-input"
            @keyup.enter="search"
            @clear="search"
          />
          <el-button type="primary" @click="search">搜索</el-button>
          <span class="muted result-count">共 {{ total }} 条需求</span>
        </div>
      </div>

      <div class="jobs-layout">
        <div v-loading="loading" class="list-area jobs-main">
          <div v-if="list.length" class="job-list">
            <JobCard v-for="item in list" :key="item.jobId" :job="item" />
          </div>
          <el-empty v-else-if="!loading" description="暂无符合条件的需求" />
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

        <aside class="jobs-aside">
          <div class="card aside-card">
            <h3>找到项目之后</h3>
            <ul class="career-list">
              <li v-for="item in howToSteps" :key="item.title">
                <span class="career-icon"><XaIcon :name="item.icon" /></span>
                <div>
                  <b>{{ item.title }}</b>
                  <p>{{ item.desc }}</p>
                </div>
              </li>
            </ul>
          </div>
          <div class="card aside-card aside-card--accent">
            <h3>有需求，找人一起做</h3>
            <p>园区企业、产业方、机构都可以发布需求。平台审核后上架，按赛道推送给入驻 OPC。</p>
            <el-button type="primary" @click="openPublish">发布需求</el-button>
          </div>
          <div class="card aside-card">
            <h3>还没入驻？</h3>
            <p>承接需求需要先入驻社区，在线提交申请，1—3 个工作日完成审核。</p>
            <router-link to="/settle" class="more-link">去入驻 →</router-link>
          </div>
        </aside>
      </div>
    </div>

    <PublishTaskDialog v-model="publishVisible" />
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { useRoute } from 'vue-router';
import { type JobItem, listJobs } from '@/api/portal';
import JobCard from '@/components/JobCard.vue';
import PageHero from '@/components/PageHero.vue';
import PublishTaskDialog from '@/components/PublishTaskDialog.vue';
import XaIcon from '@/components/XaIcon.vue';
import { useLoginGate } from '@/composables/useLoginGate';
import { jobTypes, trackOptions } from '@/constants/dicts';

const route = useRoute();
const requireLogin = useLoginGate();
const publishVisible = ref(false);
const loading = ref(true);
const list = ref<JobItem[]>([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = 10;
const filters = reactive({ jobType: '', track: '', keyword: '' });

const howToSteps = [
  { icon: 'shield', title: '入驻社区', desc: '入驻审核通过后获得承接资格' },
  { icon: 'job', title: '报名承接', desc: '附上方案、报价思路和相关案例' },
  { icon: 'check', title: '按约交付', desc: '选定后按约定交付，平台全程留痕' },
  { icon: 'flag', title: '验收沉淀', desc: '验收通过的交付沉淀为成果案例' }
];

const openPublish = () => {
  if (requireLogin('请先登录后再发布需求')) {
    publishVisible.value = true;
  }
};

const load = async () => {
  loading.value = true;
  try {
    const res = await listJobs({ ...filters, pageNum: pageNum.value, pageSize });
    list.value = res.data.rows || [];
    total.value = res.data.total || 0;
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    loading.value = false;
  }
};

const search = () => {
  pageNum.value = 1;
  load();
};

const setFilter = (key: 'jobType' | 'track', value: string) => {
  filters[key] = value;
  search();
};

onMounted(() => {
  const { jobType, publish } = route.query;
  if (typeof jobType === 'string') {
    filters.jobType = jobType;
  }
  load();
  if (publish === '1') {
    openPublish();
  }
});
</script>

<style scoped>
.hero-publish { margin-top: 24px; color: #fff; background: var(--primary); border-color: var(--primary); font-weight: 500; }

.search-input {
  width: 320px;
  max-width: 100%;
}

.jobs-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 264px;
  gap: 28px;
  align-items: start;
}

.job-list {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 12px;
}

.jobs-aside {
  display: grid;
  gap: 16px;
  padding: 28px 0 56px;
}

.aside-card {
  padding: 22px 20px;
  background: transparent;
  border-radius: 0;
  border: 0;
  border-top: 1px solid var(--portal-border);
}

.aside-card:hover {
  box-shadow: none;
}

.aside-card h3 {
  margin: 0 0 12px;
  font-family: var(--portal-display);
  font-size: 17px;
}

.aside-card p {
  margin: 0 0 14px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--portal-text-2);
}

.aside-card--accent {
  border: 0;
  border-radius: 8px;
  background: var(--teal-soft);
}

.career-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: grid;
  gap: 14px;
}

.career-list li {
  display: flex;
  gap: 12px;
}

.career-icon {
  width: 24px;
  height: 28px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  font-size: 19px;
  color: var(--c-mint);
  background: transparent;
}

.career-list b {
  font-size: 14px;
}

.career-list p {
  margin: 2px 0 0;
}

@media (max-width: 960px) {
  .jobs-layout {
    grid-template-columns: minmax(0, 1fr);
  }

  .jobs-aside {
    padding-top: 0;
  }
}
</style>

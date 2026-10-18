<template>
  <div>
    <PageHero
      kicker="接任务 · 攒作品 · 挣第一笔钱"
      title="任务广场"
      desc="企业、老师和同学发布的真实任务：短视频、小程序、设计、智能体……完成学生认证就能报名，按约交付、验收结算。"
    >
      <el-button size="large" class="hero-publish" @click="openPublish">发布任务</el-button>
    </PageHero>

    <div class="container">
      <div class="filter-bar">
        <div class="filter-row">
          <span class="filter-label">类型</span>
          <span class="chip" :class="{ active: !filters.jobType }" @click="setFilter('jobType', '')">全部</span>
          <span
            v-for="item in jobTypes"
            :key="item.value"
            class="chip"
            :class="{ active: filters.jobType === item.value }"
            @click="setFilter('jobType', item.value)"
          >
            {{ item.label }}
          </span>
        </div>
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
          <span class="filter-label">搜索</span>
          <el-input
            v-model="filters.keyword"
            placeholder="任务名称、发布方或技能关键字"
            clearable
            class="search-input"
            @keyup.enter="search"
            @clear="search"
          />
          <el-button type="primary" @click="search">搜索</el-button>
          <span class="muted result-count">共 {{ total }} 个任务</span>
        </div>
      </div>

      <div class="jobs-layout">
        <div v-loading="loading" class="list-area jobs-main">
          <div v-if="list.length" class="job-list">
            <JobCard v-for="item in list" :key="item.jobId" :job="item" />
          </div>
          <el-empty v-else-if="!loading" description="暂无符合条件的任务" />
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
            <h3>怎么接任务</h3>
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
            <h3>有活要找人做？</h3>
            <p>企业、老师、社团和同学都可以发布任务。社区审核后上架，匹配合适的同学来承接。</p>
            <el-button type="primary" @click="openPublish">发布任务</el-button>
          </div>
          <div class="card aside-card">
            <h3>还没认证？</h3>
            <p>报名任务需要先完成学生认证，填一个学信网在线验证码就行。</p>
            <router-link to="/student-verify" class="more-link">去学生认证 →</router-link>
          </div>
        </aside>
      </div>
    </div>

    <PublishTaskDialog v-model="publishVisible" />
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { type JobItem, listJobs } from '@/api/portal';
import JobCard from '@/components/JobCard.vue';
import PageHero from '@/components/PageHero.vue';
import PublishTaskDialog from '@/components/PublishTaskDialog.vue';
import XaIcon from '@/components/XaIcon.vue';
import { useLoginGate } from '@/composables/useLoginGate';
import { jobTypes, studentTracks } from '@/constants/dicts';

const requireLogin = useLoginGate();
const publishVisible = ref(false);
const loading = ref(true);
const list = ref<JobItem[]>([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = 10;
const filters = reactive({ jobType: '', track: '', keyword: '' });

const howToSteps = [
  { icon: 'shield', title: '完成学生认证', desc: '填学信网在线验证码，审核通过后就有报名资格' },
  { icon: 'job', title: '挑任务报名', desc: '附上作品或经历，说清楚你打算怎么做' },
  { icon: 'check', title: '按约交付', desc: '和发布方确认需求、交付和验收，报酬双方直接结算' },
  { icon: 'flag', title: '沉淀作品', desc: '交付过的任务，就是你作品集里最硬的一条' }
];

const openPublish = () => {
  if (requireLogin('请先登录后再发布任务')) {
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

onMounted(load);
</script>

<style scoped>
.hero-publish {
  margin-top: 24px;
  border: none;
  font-weight: 600;
  color: var(--c-primary-deep);
  background: #fff;
}

.search-input {
  width: 320px;
  max-width: 100%;
}

.jobs-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 20px;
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
  padding: 20px 22px;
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
  border-top: 3px solid var(--c-primary);
  background: linear-gradient(180deg, #fff7f5, #fff);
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
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 8px;
  font-size: 18px;
  color: var(--c-mint);
  background: #e8f0ff;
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

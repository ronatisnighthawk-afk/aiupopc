<template>
  <div class="p-2 app-container home-page">
    <section class="hero">
      <div class="hero-copy">
        <span class="hero-kicker">社区运营后台</span>
        <h1>{{ title }}</h1>
        <p>学生认证、任务和作品的审核，以及资讯、模型、智能体的日常运营，都在这里处理。待办建议每天清一次。</p>
        <div class="hero-actions">
          <el-button type="primary" @click="router.push('/portal/studentAuth')">处理学生认证</el-button>
          <el-button plain @click="router.push('/portal/job')">审核任务</el-button>
          <el-button plain @click="router.push('/portal/work')">审核作品</el-button>
          <el-button plain @click="router.push('/portal/news')">发布资讯</el-button>
        </div>
      </div>
      <div class="hero-seal">OPC</div>
    </section>

    <section class="panel">
      <div class="panel-head">
        <h2>待办事项</h2>
        <el-button link type="primary" :loading="loading" @click="loadStats">刷新</el-button>
      </div>
      <div v-loading="loading" class="todo-grid">
        <article
          v-for="item in todos"
          :key="item.path"
          class="todo-card"
          :class="{ 'is-pending': item.count > 0 }"
          @click="router.push(item.path)"
        >
          <span class="card-label">{{ item.label }}</span>
          <strong>{{ item.count }}</strong>
          <span class="card-link">{{ item.count > 0 ? '去处理 →' : '暂无待办' }}</span>
        </article>
      </div>
    </section>

    <section class="panel">
      <div class="panel-head">
        <h2>内容概览</h2>
        <span class="panel-sub">门户上已上架的内容</span>
      </div>
      <div v-loading="loading" class="stat-grid">
        <article v-for="item in contents" :key="item.path" class="stat-card" @click="router.push(item.path)">
          <span class="card-label">{{ item.label }}</span>
          <strong>{{ item.count }}</strong>
        </article>
      </div>
    </section>
  </div>
</template>

<script setup name="Index" lang="ts">
import { getPortalStats } from '@/api/portal/stats';
import type { PortalStatsVO } from '@/api/portal/stats/types';

const title = import.meta.env.VITE_APP_TITLE;
const router = useRouter();
const loading = ref(false);
const stats = ref<PortalStatsVO>({
  pendingStudentAuth: 0,
  pendingTask: 0,
  pendingWork: 0,
  pendingOpcApply: 0,
  pendingJobApply: 0,
  pendingCooperationApply: 0,
  pendingComputeApply: 0,
  jobCount: 0,
  modelCount: 0,
  agentCount: 0,
  computeCount: 0,
  newsCount: 0,
  verifiedStudentCount: 0,
  workCount: 0
});

const todos = computed(() => [
  { label: '学生认证', count: stats.value.pendingStudentAuth, path: '/portal/studentAuth' },
  { label: '任务审核', count: stats.value.pendingTask, path: '/portal/job' },
  { label: '作品审核', count: stats.value.pendingWork, path: '/portal/work' },
  { label: '任务报名', count: stats.value.pendingJobApply, path: '/portal/jobApply' },
  { label: '加入申请', count: stats.value.pendingOpcApply, path: '/portal/opcApply' },
  { label: '合作申请', count: stats.value.pendingCooperationApply, path: '/portal/cooperationApply' },
  { label: '算力申请', count: stats.value.pendingComputeApply, path: '/portal/computeApply' }
]);

const contents = computed(() => [
  { label: '已认证学生', count: stats.value.verifiedStudentCount, path: '/portal/studentAuth' },
  { label: '上架任务', count: stats.value.jobCount, path: '/portal/job' },
  { label: '公开作品', count: stats.value.workCount, path: '/portal/work' },
  { label: '模型', count: stats.value.modelCount, path: '/portal/model' },
  { label: '智能体', count: stats.value.agentCount, path: '/portal/agent' },
  { label: '算力资源', count: stats.value.computeCount, path: '/portal/compute' },
  { label: '资讯', count: stats.value.newsCount, path: '/portal/news' }
]);

/** 拉取待办与内容统计，没有权限时保持为 0 */
const loadStats = async () => {
  loading.value = true;
  try {
    const { data } = await getPortalStats();
    stats.value = data;
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  loadStats();
});
</script>

<style lang="scss" scoped>
.home-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.hero {
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 28px 32px;
  border-radius: 14px;
  color: #fff;
  background:
    radial-gradient(520px 220px at 88% 0%, rgba(120, 214, 255, 0.28), transparent 60%),
    linear-gradient(118deg, #12306f, #1b4fd0 50%, #0f9b8a 130%);
}

.hero-kicker {
  font-size: 13px;
  letter-spacing: 1px;
  color: #cfe3ff;
}

.hero h1 {
  margin: 10px 0 8px;
  font-size: 26px;
  letter-spacing: 1px;
}

.hero p {
  margin: 0 0 18px;
  max-width: 640px;
  line-height: 1.8;
  color: rgba(255, 255, 255, 0.82);
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.hero-seal {
  width: 92px;
  height: 92px;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  border-radius: 10px;
  font-size: 30px;
  font-weight: 700;
  letter-spacing: 2px;
  color: #fff;
  background: rgba(255, 255, 255, 0.12);
  box-shadow: inset 0 0 0 2px rgba(255, 255, 255, 0.35);
}

.panel {
  padding: 20px 22px;
  border-radius: 14px;
  background: var(--app-content-bg, #fff);
  border: 1px solid var(--el-border-color-lighter);
}

.panel-head {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 16px;
}

.panel-head h2 {
  margin: 0;
  font-size: 18px;
}

.panel-sub {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.panel-head .el-button {
  margin-left: auto;
}

.todo-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 14px;
}

.todo-card,
.stat-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 18px 20px;
  border-radius: 12px;
  cursor: pointer;
  border: 1px solid var(--el-border-color-lighter);
  background: var(--el-fill-color-blank);
  transition:
    border-color 0.2s,
    box-shadow 0.2s,
    transform 0.2s;
}

.todo-card:hover,
.stat-card:hover {
  transform: translateY(-2px);
  border-color: #e9b8b8;
  box-shadow: 0 10px 24px rgba(200, 22, 30, 0.1);
}

.card-label {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.todo-card strong,
.stat-card strong {
  font-size: 30px;
  line-height: 1.2;
  color: var(--el-text-color-primary);
}

.todo-card.is-pending {
  border-color: #f0c2c2;
  background: linear-gradient(180deg, #fff6f5, var(--el-fill-color-blank));
}

.todo-card.is-pending strong {
  color: #c8161e;
}

.card-link {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.todo-card.is-pending .card-link {
  color: #c8161e;
}

@media (max-width: 1200px) {
  .todo-grid,
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .hero {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>

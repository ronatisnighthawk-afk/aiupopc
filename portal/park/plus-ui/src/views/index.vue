<template>
  <div class="p-2 app-container home-page">
    <section class="hero">
      <div class="hero-copy">
        <span class="hero-kicker">{{ copy.kicker }}</span>
        <h1>{{ title }}</h1>
        <p>{{ copy.desc }}</p>
        <div class="hero-actions">
          <el-button
            v-for="(item, index) in copy.actions"
            :key="item.path"
            :type="index === 0 ? 'primary' : undefined"
            :plain="index > 0"
            @click="router.push(item.path)"
          >
            {{ item.label }}
          </el-button>
        </div>
      </div>
      <img class="hero-logo" src="@/assets/logo/logo.svg" alt="logo" />
    </section>

    <section class="panel">
      <div class="panel-head">
        <h2>核心指标</h2>
        <span class="panel-sub">实时统计</span>
        <el-button link type="primary" :loading="loading" @click="loadStats">刷新</el-button>
      </div>
      <div v-loading="loading" class="kpi-grid">
        <article v-for="item in kpis" :key="item.label" class="kpi-card" @click="item.path && router.push(item.path)">
          <span class="card-label">{{ item.label }}</span>
          <strong>{{ item.count }}</strong>
          <span class="card-link">{{ item.note }}</span>
        </article>
      </div>
    </section>

    <section class="panel">
      <div class="panel-head">
        <h2>待办事项</h2>
      </div>
      <div v-loading="loading" class="todo-grid">
        <article
          v-for="item in todos"
          :key="item.label"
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

    <section v-if="!isPlatform" class="panel">
      <div class="panel-head">
        <h2>内容概览</h2>
        <span class="panel-sub">门户上已上架的内容</span>
      </div>
      <div v-loading="loading" class="stat-grid">
        <article v-for="item in contents" :key="item.label" class="stat-card" @click="router.push(item.path)">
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
/** 公共 AI 平台的运营后台（VITE_APP_EDITION=platform）：只做 AI 办公、兑换码、模型 API 与企业采购，首页换成对应的入口和指标 */
const isPlatform = import.meta.env.VITE_APP_EDITION === 'platform';
const copy = isPlatform
  ? {
      kicker: '平台运营管理',
      desc: '申请中心统一跟进四类申请，钱包与券补管券种、批量发券和券补报表；AI 办公产品与咨询线索、推广渠道和兑换码、模型 API 与企业采购也都在这里处理。',
      actions: [
        { label: '申请中心', path: '/applyCenter' },
        { label: '批量发券', path: '/wallet/voucherBatch' },
        { label: '券补报表', path: '/wallet/voucherReport' },
        { label: '处理咨询线索', path: '/office/officeLead' },
        { label: '生成兑换码', path: '/office/redeemCode' },
        { label: 'AI 办公产品', path: '/office/officeProduct' },
        { label: '推广渠道', path: '/office/promoChannel' },
        { label: '采购与合作申请', path: '/service/cooperationApply' }
      ]
    }
  : {
      kicker: '社区经营管理平台',
      desc: '入驻审核、需求撮合、服务派单、内容与活动运营都在这里处理；核心指标实时汇总，待办建议每天清一次。',
      actions: [
        { label: '打开运营驾驶舱', path: '/insight/cockpit' },
        { label: '审核入驻申请', path: '/settle/opcApply' },
        { label: '审核需求', path: '/market/job' },
        { label: '处理服务申请', path: '/service/cooperationApply' },
        { label: '发布内容', path: '/portal/news' }
      ]
    };
const router = useRouter();
const loading = ref(false);
const stats = ref<PortalStatsVO>({
  pendingOpcApply: 0,
  pendingJobApply: 0,
  pendingCooperationApply: 0,
  pendingComputeApply: 0,
  pendingTask: 0,
  pendingWork: 0,
  jobCount: 0,
  modelCount: 0,
  agentCount: 0,
  computeCount: 0,
  newsCount: 0,
  workCount: 0,
  settledCount: 0,
  memberCount: 0,
  matchCount: 0,
  serviceCount: 0
});

const kpis = computed(() => isPlatform ? [
  { label: '注册用户', count: stats.value.memberCount, note: '平台注册账号', path: '' },
  { label: '上架模型', count: stats.value.modelCount, note: '模型 API 可调用', path: '/ai/model' },
  { label: '采购与合作', count: stats.value.serviceCount, note: '累计提交的申请', path: '/service/cooperationApply' }
] : [
  { label: '已入驻 OPC', count: stats.value.settledCount, note: '审核通过的入驻主体', path: '/settle/opcApply' },
  { label: '注册会员', count: stats.value.memberCount, note: '门户注册账号', path: '' },
  { label: '在架需求', count: stats.value.jobCount, note: '供需大厅已上架', path: '/market/job' },
  { label: '承接报名', count: stats.value.matchCount, note: '累计报名（不含撤回）', path: '/market/jobApply' },
  { label: '服务申请', count: stats.value.serviceCount, note: '服务、政策辅导、活动报名', path: '/service/cooperationApply' },
  { label: '公开作品', count: stats.value.workCount, note: 'OPC 作品展厅', path: '/market/work' }
]);

const todos = computed(() => isPlatform ? [
  { label: '采购与合作', count: stats.value.pendingCooperationApply, path: '/service/cooperationApply' }
] : [
  { label: '入驻申请', count: stats.value.pendingOpcApply, path: '/settle/opcApply' },
  { label: '需求审核', count: stats.value.pendingTask, path: '/market/job' },
  { label: '承接报名', count: stats.value.pendingJobApply, path: '/market/jobApply' },
  { label: '服务与合作', count: stats.value.pendingCooperationApply, path: '/service/cooperationApply' },
  { label: '算力申请', count: stats.value.pendingComputeApply, path: '/service/computeApply' },
  { label: '作品审核', count: stats.value.pendingWork, path: '/market/work' }
]);

const contents = computed(() => [
  { label: '模型', count: stats.value.modelCount, path: '/ai/model' },
  { label: '智能体', count: stats.value.agentCount, path: '/ai/agent' },
  { label: '算力资源', count: stats.value.computeCount, path: '/ai/compute' },
  { label: '资讯与活动', count: stats.value.newsCount, path: '/portal/news' },
  { label: '在架需求', count: stats.value.jobCount, path: '/market/job' }
]);

/** 拉取指标、待办与内容统计，没有权限时保持为 0 */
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
    radial-gradient(520px 220px at 88% 0%, rgba(143, 227, 209, 0.28), transparent 60%),
    linear-gradient(118deg, #12306f, #1b4fd0 50%, #10a88f 130%);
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

.hero-logo {
  width: 96px;
  height: 96px;
  flex-shrink: 0;
  border-radius: 24px;
  box-shadow: 0 0 0 6px rgba(255, 255, 255, 0.12);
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

.kpi-grid,
.todo-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 14px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 14px;
}

.kpi-card,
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

.kpi-card {
  border-color: #dbe6fb;
  background: linear-gradient(160deg, #f3f7ff, var(--el-fill-color-blank));
}

.kpi-card:hover,
.todo-card:hover,
.stat-card:hover {
  transform: translateY(-2px);
  border-color: #b9cdf6;
  box-shadow: 0 10px 24px rgba(27, 79, 208, 0.1);
}

.card-label {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.kpi-card strong,
.todo-card strong,
.stat-card strong {
  font-size: 30px;
  line-height: 1.2;
  color: var(--el-text-color-primary);
}

.kpi-card strong {
  color: #1b4fd0;
}

.todo-card.is-pending {
  border-color: #ffd2b8;
  background: linear-gradient(180deg, #fff7f2, var(--el-fill-color-blank));
}

.todo-card.is-pending strong {
  color: #e8590c;
}

.card-link {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.todo-card.is-pending .card-link {
  color: #e8590c;
}

@media (max-width: 1200px) {
  .kpi-grid,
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

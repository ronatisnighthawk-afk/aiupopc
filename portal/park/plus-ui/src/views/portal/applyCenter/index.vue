<template>
  <div class="p-2 app-container portal-apply-center-page">
    <div class="kind-cards">
      <button
        v-for="k in kindCards"
        :key="k.value"
        type="button"
        class="kind-card"
        :class="{ on: queryParams.kind === k.value }"
        @click="pickKind(k.value)"
      >
        <span class="kind-name">{{ k.label }}</span>
        <b>{{ k.todo }}</b>
        <small>待处理 · 共 {{ k.total }}</small>
      </button>
    </div>

    <div class="search-wrap">
      <el-card shadow="hover" class="search-panel" :class="{ 'is-collapsed': !showSearch }">
        <template #header>
          <div class="panel-heading search-panel-toggle" @click.stop="showSearch = !showSearch">
            <div>
              <span class="panel-kicker">Search Filters</span>
              <h3>筛选条件</h3>
            </div>
          </div>
        </template>
        <el-form ref="queryFormRef" :model="queryParams" :inline="true" class="query-form">
          <el-form-item label="类型" prop="kind">
            <el-select v-model="queryParams.kind" placeholder="全部" clearable>
              <el-option v-for="k in KINDS" :key="k.value" :label="k.label" :value="k.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="处理阶段" prop="stage">
            <el-select v-model="queryParams.stage" placeholder="全部" clearable>
              <el-option v-for="(label, value) in STAGES" :key="value" :label="label" :value="value" />
            </el-select>
          </el-form-item>
          <el-form-item label="来源" prop="source">
            <el-select v-model="queryParams.source" placeholder="全部" clearable>
              <el-option label="AI 平台" value="ai" />
              <el-option label="园区版" value="park" />
              <el-option label="校园版" value="edu" />
            </el-select>
          </el-form-item>
          <el-form-item label="关键词" prop="keyword">
            <el-input v-model="queryParams.keyword" placeholder="标题、单位、电话" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
          </el-form-item>
        </el-form>
      </el-card>
    </div>

    <el-card shadow="hover" class="table-panel">
      <template #header>
        <div class="toolbar-shell">
          <div class="table-heading">
            <span class="panel-kicker">Application Center</span>
            <h3>申请中心</h3>
            <p>
              共 {{ total }} 条。AI 办公咨询、算力申请、采购与合作在本后台对应页面处理（点「去处理」直接打开）；入驻申请和学生认证仍在各门户后台审核，
              审核结果会自动同步到这里，审核通过时按「钱包与券补 → 券种与规则」里开启的规则自动发券。
            </p>
          </div>
          <div class="toolbar-actions">
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="refresh"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="rows">
        <el-table-column label="类型" align="center" width="110">
          <template #default="scope">
            <el-tag size="small" :type="kindOf(scope.row.kind).type">{{ kindLabel(scope.row) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="标题" min-width="220" :show-overflow-tooltip="true">
          <template #default="scope">{{ titleOf(scope.row) }}</template>
        </el-table-column>
        <el-table-column label="单位 / 申请人" min-width="160" :show-overflow-tooltip="true">
          <template #default="scope">
            <div>{{ scope.row.applicant || '-' }}</div>
            <div class="sub-text">{{ [scope.row.contactName, scope.row.contactPhone].filter(Boolean).join(' · ') }}</div>
          </template>
        </el-table-column>
        <el-table-column label="来源" align="center" width="130" :show-overflow-tooltip="true">
          <template #default="scope">
            <div>{{ sourceLabel(scope.row.source) }}</div>
            <div v-if="scope.row.sourceHost" class="sub-text">{{ scope.row.sourceHost }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" width="100">
          <template #default="scope">
            <dict-tag :options="statusOptions(scope.row.kind)" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="阶段" align="center" width="90">
          <template #default="scope">
            <el-tag size="small" effect="plain" :type="stageType(scope.row.stage)">{{ STAGES[scope.row.stage] || scope.row.stage }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最近处理" min-width="180" :show-overflow-tooltip="true">
          <template #default="scope">
            <div>{{ lastLine(scope.row.note) || '-' }}</div>
            <div v-if="scope.row.voucherNote" class="voucher-note">{{ scope.row.voucherNote }}</div>
          </template>
        </el-table-column>
        <el-table-column label="提交时间" align="center" prop="submitTime" width="165" />
        <el-table-column label="操作" align="center" width="110" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-button link type="primary" @click="goHandle(scope.row)">
              {{ isPortalKind(scope.row.kind) ? '去门户后台 ↗' : '去处理' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <pagination
        v-show="total > 0"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        :total="total"
        @pagination="getList"
      />
    </el-card>
  </div>
</template>

<script setup name="PortalApplyCenter" lang="ts">
import { applyCenterCounts, listApplyCenter } from '@/api/portal/wallet';
import type { ApplyCenterQuery, ApplyCenterVO } from '@/api/portal/wallet/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useDict } from '@/utils/dict';

type TagType = 'primary' | 'success' | 'info' | 'warning' | 'danger';

const { portal_office_lead_status, portal_apply_status, portal_coop_status, portal_coop_type } = toRefs<any>(
  useDict('portal_office_lead_status', 'portal_apply_status', 'portal_coop_status', 'portal_coop_type')
);

const KINDS: Array<{ value: string; label: string; type: TagType }> = [
  { value: 'office', label: 'AI 办公咨询', type: 'primary' },
  { value: 'compute', label: '算力申请', type: 'warning' },
  { value: 'coop', label: '采购与合作', type: 'info' },
  { value: 'settle', label: '入驻申请', type: 'success' },
  { value: 'student', label: '学生认证', type: 'success' }
];
const STAGES: Record<string, string> = { todo: '待处理', doing: '跟进中', done: '已办结', closed: '已关闭' };
const SOURCES: Record<string, string> = { park: '园区版', edu: '校园版' };

/**
 * 入驻申请、学生认证在门户后台审核：园区版「入驻管理 → 入驻申请」，校园版「门户管理 → 加入申请 / 学生认证」。
 * 门户后台地址由部署脚本写进构建参数（VITE_APP_PARK_ADMIN_URL / VITE_APP_EDU_ADMIN_URL）
 */
const PORTAL_ADMIN: Record<string, string> = {
  park: (import.meta.env.VITE_APP_PARK_ADMIN_URL || 'https://park-ops.aiupopc.cn').replace(/\/$/, ''),
  edu: (import.meta.env.VITE_APP_EDU_ADMIN_URL || 'https://edu-ops.aiupopc.cn').replace(/\/$/, '')
};
const PORTAL_PATH: Record<string, string> = {
  'park:settle': '/settle/opcApply',
  'edu:settle': '/portal/opcApply',
  'edu:student': '/portal/studentAuth'
};
/** 本后台的处理页（申请中心带 id 过去，打开后直接弹出这一条） */
const LOCAL_PATH: Record<string, string> = {
  office: '/office/officeLead',
  compute: '/service/computeApply',
  coop: '/service/cooperationApply'
};

const router = useRouter();
const rows = ref<ApplyCenterVO[]>([]);
const total = ref(0);
const counts = ref<Record<string, Record<string, number>>>({});
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();

const queryParams = ref<ApplyCenterQuery>({ pageNum: 1, pageSize: 20, kind: '', stage: '', source: '', keyword: '' });

const kindCards = computed(() =>
  KINDS.map(k => {
    const byStage = counts.value[k.value] || {};
    return {
      ...k,
      todo: byStage.todo || 0,
      total: Object.values(byStage).reduce((sum, n) => sum + n, 0)
    };
  })
);

const kindOf = (kind: string) => KINDS.find(k => k.value === kind) || { value: kind, label: kind, type: 'info' as TagType };
const kindLabel = (row: ApplyCenterVO) => (row.kind === 'settle' && row.source === 'edu' ? '加入申请' : kindOf(row.kind).label);
const isPortalKind = (kind: string) => kind === 'settle' || kind === 'student';
const sourceLabel = (source?: string) => (source ? SOURCES[source] || source : 'AI 平台');
const stageType = (stage: string): TagType => ({ todo: 'danger', doing: 'warning', done: 'success' })[stage] as TagType || 'info';
const lastLine = (note?: string) => (note || '').split('\n').filter(Boolean).pop() || '';

const statusOptions = (kind: string) =>
  kind === 'office' ? portal_office_lead_status.value : kind === 'coop' ? portal_coop_status.value : portal_apply_status.value;

const titleOf = (row: ApplyCenterVO) => {
  if (row.kind === 'office') {
    return `${row.title} · ${row.subType === '1' ? '申请试用' : '采购咨询'}`;
  }
  if (row.kind === 'coop') {
    const type = (portal_coop_type.value || []).find((d: any) => d.value === row.subType)?.label || '合作需求';
    return row.title ? `${type}：${row.title}` : type;
  }
  return row.title || '-';
};

const getList = async () => {
  await withLoading(async () => {
    const res = await listApplyCenter(queryParams.value);
    rows.value = res.data?.rows;
    total.value = res.data?.total;
  });
};

const loadCounts = async () => {
  try {
    counts.value = (await applyCenterCounts()).data || {};
  } catch {
    counts.value = {};
  }
};

const refresh = () => {
  getList();
  loadCounts();
};

const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};

const pickKind = (kind: string) => {
  queryParams.value.kind = queryParams.value.kind === kind ? '' : kind;
  queryParams.value.stage = queryParams.value.kind ? 'todo' : '';
  handleQuery();
};

const { resetQuery } = useSearchReset({
  queryFormRef,
  queryParams,
  pageNumKey: 'pageNum',
  afterReset: () => {
    handleQuery();
  }
});

/** 去处理：本后台的三类打开对应页面并弹出这一条；入驻、学生认证打开门户后台 */
const goHandle = (row: ApplyCenterVO) => {
  if (isPortalKind(row.kind)) {
    const source = row.source || 'park';
    const path = PORTAL_PATH[`${source}:${row.kind}`];
    window.open(`${PORTAL_ADMIN[source]}${path}?id=${row.extApplyId}`, '_blank', 'noopener');
    return;
  }
  router.push({ path: LOCAL_PATH[row.kind], query: { id: String(row.refId) } });
};

onMounted(refresh);
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.kind-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 12px;
  margin-bottom: 12px;
}

.kind-card {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
  padding: 14px 16px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  background: var(--el-bg-color);
  cursor: pointer;
  text-align: left;
}

.kind-card.on {
  border-color: var(--el-color-primary);
  box-shadow: 0 0 0 1px var(--el-color-primary) inset;
}

.kind-name {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.kind-card b {
  font-size: 24px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.kind-card small {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.sub-text {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.voucher-note {
  font-size: 12px;
  color: var(--el-color-success);
}
</style>

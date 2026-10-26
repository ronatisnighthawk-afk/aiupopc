<template>
  <div class="p-2 app-container portal-compute-apply-page">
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
          <el-form-item label="企业名称" prop="companyName">
            <el-input v-model="queryParams.companyName" placeholder="请输入企业名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="联系电话" prop="contactPhone">
            <el-input v-model="queryParams.contactPhone" placeholder="请输入联系电话" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="算力产品" prop="computeName">
            <el-input v-model="queryParams.computeName" placeholder="请输入产品名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select v-model="queryParams.status" placeholder="全部" clearable>
              <el-option v-for="dict in portal_apply_status" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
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
            <span class="panel-kicker">Compute Applications</span>
            <h3>算力申请</h3>
            <p>共 {{ total }} 条申请，来自门户用户在「算力资源」页面的在线提交。</p>
          </div>
          <div class="toolbar-actions">
            <el-button
              v-hasPermi="['portal:computeApply:remove']"
              type="danger"
              plain
              icon="Delete"
              :disabled="multiple"
              @click="handleDelete()"
            >
              删除
            </el-button>
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="applyList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="算力产品" prop="computeName" min-width="170" :show-overflow-tooltip="true" />
        <el-table-column label="企业名称" prop="companyName" min-width="160" :show-overflow-tooltip="true" />
        <el-table-column label="联系人" align="center" prop="contactName" width="90" />
        <el-table-column label="联系电话" align="center" prop="contactPhone" width="130" />
        <el-table-column label="数量" align="center" prop="quantity" width="70" />
        <el-table-column label="时长(月)" align="center" prop="durationMonths" width="80" />
        <el-table-column label="状态" align="center" prop="status" width="90">
          <template #default="scope">
            <dict-tag :options="portal_apply_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="券抵扣" align="center" width="90">
          <template #default="scope">{{ scope.row.voucherAmount ? `${money(scope.row.voucherAmount)} 元` : '-' }}</template>
        </el-table-column>
        <el-table-column label="来源站点" align="center" prop="sourceHost" min-width="130" :show-overflow-tooltip="true">
          <template #default="scope">{{ scope.row.sourceHost || '-' }}</template>
        </el-table-column>
        <el-table-column label="申请账号" align="center" prop="createByName" min-width="130" :show-overflow-tooltip="true">
          <template #default="scope">
            <template v-if="scope.row.extSource">
              <el-tag size="small" type="info">{{ sourceLabel(scope.row.extSource) }}</el-tag>
              用户 {{ scope.row.extUserId }}
            </template>
            <template v-else>{{ scope.row.createByName || '-' }}</template>
          </template>
        </el-table-column>
        <el-table-column label="申请时间" align="center" prop="createTime" width="170" />
        <el-table-column label="操作" align="center" width="130" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="详情" placement="top">
              <el-button link type="primary" icon="View" @click="handleDetail(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.status === '0'" content="审核" placement="top">
              <el-button
                v-hasPermi="['portal:computeApply:audit']"
                link
                type="primary"
                icon="Stamp"
                @click="handleAudit(scope.row)"
              ></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button
                v-hasPermi="['portal:computeApply:remove']"
                link
                type="primary"
                icon="Delete"
                @click="handleDelete(scope.row)"
              ></el-button>
            </el-tooltip>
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

    <el-dialog v-model="detailDialog.visible" title="申请详情" width="720px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="算力产品" :span="2">{{ detail.computeName }}</el-descriptions-item>
        <el-descriptions-item label="企业名称" :span="2">{{ detail.companyName }}</el-descriptions-item>
        <el-descriptions-item label="联系人">{{ detail.contactName }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ detail.contactPhone }}</el-descriptions-item>
        <el-descriptions-item label="数量">{{ detail.quantity }} 台</el-descriptions-item>
        <el-descriptions-item label="租用时长">{{ detail.durationMonths }} 个月</el-descriptions-item>
        <el-descriptions-item label="用途说明" :span="2">{{ detail.purpose || '-' }}</el-descriptions-item>
        <el-descriptions-item label="来源站点" :span="2">{{ detail.sourceHost || '-' }}</el-descriptions-item>
        <el-descriptions-item label="申请账号">
          <template v-if="detail.extSource">{{ sourceLabel(detail.extSource) }}用户 {{ detail.extUserId }}</template>
          <template v-else>{{ detail.createByName || '-' }}</template>
        </el-descriptions-item>
        <el-descriptions-item label="申请时间">{{ detail.createTime }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <dict-tag :options="portal_apply_status" :value="detail.status" />
        </el-descriptions-item>
        <el-descriptions-item label="审核人">{{ detail.auditByName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="审核时间" :span="2">{{ detail.auditTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="审核意见" :span="2">{{ detail.auditRemark || '-' }}</el-descriptions-item>
        <el-descriptions-item label="算力券抵扣" :span="2">{{ detail.voucherAmount ? `${detail.voucherAmount} 元` : '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog v-model="auditDialog.visible" title="审核申请" width="520px" append-to-body destroy-on-close>
      <el-form ref="auditFormRef" :model="auditForm" :rules="auditRules" label-width="80px">
        <el-form-item label="审核结果" prop="status">
          <el-radio-group v-model="auditForm.status">
            <el-radio value="1">通过</el-radio>
            <el-radio value="2">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审核意见" prop="auditRemark">
          <el-input v-model="auditForm.auditRemark" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="会展示给申请人" />
        </el-form-item>
        <el-form-item v-if="auditForm.status === '1'" label="算力券">
          <div v-loading="vouchersLoading" class="voucher-box">
            <template v-if="vouchers.length">
              <div v-for="v in vouchers" :key="v.voucherId" class="voucher-line">
                {{ v.voucherName }}：剩余 {{ money(v.remainAmount) }} 元，{{ (v.expireTime || '').slice(0, 10) }} 到期
              </div>
              <div class="voucher-input">
                抵扣
                <el-input-number v-model="auditForm.voucherAmount" :min="0" :max="voucherTotal" :precision="2" :step="10" controls-position="right" />
                元（最多 {{ money(voucherTotal) }} 元，按到期先后扣）
              </div>
              <div class="voucher-hint">抵扣和审核一起生效；开通交付仍按原流程人工处理。</div>
            </template>
            <span v-else class="voucher-hint">{{ vouchersLoading ? '正在查询…' : '申请人没有可用的算力券（或没有关联 AI 平台账号）' }}</span>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="auditing" @click="submitAudit">确 定</el-button>
          <el-button @click="closeAuditDialog">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="PortalComputeApply" lang="ts">
import {
  auditPortalComputeApply,
  delPortalComputeApply,
  getPortalComputeApply,
  listComputeApplyVouchers,
  listPortalComputeApply
} from '@/api/portal/computeApply';
import type { VoucherVO } from '@/api/portal/wallet/types';
import type {
  PortalComputeApplyAuditForm,
  PortalComputeApplyQuery,
  PortalComputeApplyVO
} from '@/api/portal/computeApply/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useDialogState } from '@/hooks/dialog/useDialogState';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';

const { portal_apply_status } = toRefs<any>(useDict('portal_apply_status'));

// 园区版、校园版门户提交的申请由门户后端转到平台，记下来源版本和该版本里的用户ID
const SOURCE_LABELS: Record<string, string> = { park: '园区版', edu: '校园版' };
const sourceLabel = (source: string) => SOURCE_LABELS[source] || source;

const applyList = ref<PortalComputeApplyVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const auditFormRef = ref<ElFormInstance>();
const auditing = ref(false);

const queryParams = ref<PortalComputeApplyQuery>({
  pageNum: 1,
  pageSize: 10,
  companyName: '',
  contactPhone: '',
  computeName: '',
  status: ''
});

const detail = ref<PortalComputeApplyVO>({} as PortalComputeApplyVO);
const auditForm = ref<PortalComputeApplyAuditForm>({ applyId: undefined, status: '1', auditRemark: '', voucherAmount: 0 });
/** 申请人可用的算力券（规则 3：审核通过时可以选择用券抵扣，交付仍走人工） */
const vouchers = ref<VoucherVO[]>([]);
const vouchersLoading = ref(false);
const voucherTotal = computed(() => vouchers.value.reduce((sum, v) => sum + Number(v.remainAmount || 0), 0));
const money = (value?: number | string | null) => Number(value || 0).toFixed(2);
const route = useRoute();
const auditRules = {
  status: [{ required: true, message: '请选择审核结果', trigger: 'change' }]
};

const { ids, multiple, handleSelectionChange } = useTableSelection<PortalComputeApplyVO>(item => item.applyId);
const { dialog: detailDialog, openDialog: openDetailDialog } = useDialogState('申请详情');
const { dialog: auditDialog, openDialog: openAuditDialog, closeDialog: closeAuditDialog } = useDialogState('审核申请');

/** 查询申请列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listPortalComputeApply(queryParams.value);
    applyList.value = res.data?.rows;
    total.value = res.data?.total;
  });
};

/** 搜索 */
const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};

const { resetQuery } = useSearchReset({
  queryFormRef,
  queryParams,
  pageNumKey: 'pageNum',
  afterReset: () => {
    handleQuery();
  }
});

/** 详情 */
const handleDetail = async (row: PortalComputeApplyVO) => {
  const { data } = await getPortalComputeApply(row.applyId);
  detail.value = data;
  openDetailDialog();
};

/** 打开审核：同时查申请人可用的算力券 */
const handleAudit = async (row: PortalComputeApplyVO) => {
  auditForm.value = { applyId: row.applyId, status: '1', auditRemark: '', voucherAmount: 0 };
  vouchers.value = [];
  openAuditDialog();
  vouchersLoading.value = true;
  try {
    vouchers.value = (await listComputeApplyVouchers(row.applyId)).data || [];
  } finally {
    vouchersLoading.value = false;
  }
};

/** 提交审核 */
const submitAudit = () => {
  auditFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      return;
    }
    const deduct = auditForm.value.status === '1' ? Number(auditForm.value.voucherAmount || 0) : 0;
    if (deduct > 0) {
      await modal.confirm(`审核通过，并从申请人的算力券里抵扣 ${money(deduct)} 元？`);
    }
    auditing.value = true;
    try {
      await auditPortalComputeApply({ ...auditForm.value, voucherAmount: deduct });
      modal.msgSuccess('审核完成');
      closeAuditDialog();
      await getList();
    } finally {
      auditing.value = false;
    }
  });
};

/** 删除 */
const handleDelete = async (row?: Partial<PortalComputeApplyVO>) => {
  const applyIds = row?.applyId || ids.value;
  await modal.confirm('是否确认删除选中的申请记录？');
  await delPortalComputeApply(applyIds);
  await getList();
  modal.msgSuccess('删除成功');
};

onMounted(async () => {
  getList();
  // 从申请中心「去处理」过来：直接打开这一条（待审核的打开审核，其他打开详情）
  const id = route.query.id as string | undefined;
  if (id) {
    const { data } = await getPortalComputeApply(id);
    if (data) {
      data.status === '0' ? handleAudit(data) : handleDetail(data);
    }
  }
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.voucher-box {
  width: 100%;
  min-height: 32px;
  line-height: 1.8;
}

.voucher-line,
.voucher-hint {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.voucher-input {
  margin: 6px 0;
}
</style>

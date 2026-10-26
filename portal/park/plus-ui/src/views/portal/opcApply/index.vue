<template>
  <div class="p-2 app-container portal-opc-apply-page">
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
          <el-form-item label="申请人" prop="applicantName">
            <el-input v-model="queryParams.applicantName" placeholder="请输入申请人" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="联系电话" prop="contactPhone">
            <el-input v-model="queryParams.contactPhone" placeholder="请输入联系电话" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="项目名称" prop="projectName">
            <el-input v-model="queryParams.projectName" placeholder="请输入项目名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="产业方向" prop="industry">
            <el-select v-model="queryParams.industry" placeholder="全部" clearable>
              <el-option v-for="dict in portal_opc_industry" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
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
            <span class="panel-kicker">OPC Applications</span>
            <h3>OPC 入驻申请</h3>
            <p>共 {{ total }} 条申请，来自门户「OPC 创业」页面的在线提交。</p>
          </div>
          <div class="toolbar-actions">
            <el-button
              v-hasPermi="['portal:opcApply:remove']"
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
        <el-table-column label="项目名称" prop="projectName" min-width="170" :show-overflow-tooltip="true" />
        <el-table-column label="申请人" align="center" prop="applicantName" width="100" />
        <el-table-column label="联系电话" align="center" prop="contactPhone" width="130" />
        <el-table-column label="产业方向" align="center" prop="industry" width="150">
          <template #default="scope">
            <dict-tag :options="portal_opc_industry" :value="scope.row.industry" />
          </template>
        </el-table-column>
        <el-table-column label="入驻形式" align="center" prop="settleType" width="120">
          <template #default="scope">
            <dict-tag :options="portal_opc_settle_type" :value="scope.row.settleType" />
          </template>
        </el-table-column>
        <el-table-column label="团队" align="center" prop="teamSize" width="70" />
        <el-table-column label="状态" align="center" prop="status" width="90">
          <template #default="scope">
            <dict-tag :options="portal_apply_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="申请账号" align="center" prop="createByName" width="110" />
        <el-table-column label="申请时间" align="center" prop="createTime" width="170" />
        <el-table-column label="操作" align="center" width="130" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="详情" placement="top">
              <el-button link type="primary" icon="View" @click="handleDetail(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.status === '0'" content="审核" placement="top">
              <el-button v-hasPermi="['portal:opcApply:audit']" link type="primary" icon="Stamp" @click="handleAudit(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button v-hasPermi="['portal:opcApply:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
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

    <el-dialog v-model="detailDialog.visible" title="入驻申请详情" width="760px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="项目名称" :span="2">{{ detail.projectName }}</el-descriptions-item>
        <el-descriptions-item label="申请人">{{ detail.applicantName }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ detail.contactPhone }}</el-descriptions-item>
        <el-descriptions-item label="电子邮箱">{{ detail.email || '-' }}</el-descriptions-item>
        <el-descriptions-item label="主体类型">
          <dict-tag :options="portal_opc_entity_type" :value="detail.entityType" />
        </el-descriptions-item>
        <el-descriptions-item label="企业名称">{{ detail.companyName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="信用代码">{{ detail.creditCode || '-' }}</el-descriptions-item>
        <el-descriptions-item label="产业方向">
          <dict-tag :options="portal_opc_industry" :value="detail.industry" />
        </el-descriptions-item>
        <el-descriptions-item label="入驻形式">
          <dict-tag :options="portal_opc_settle_type" :value="detail.settleType" />
        </el-descriptions-item>
        <el-descriptions-item label="团队人数">{{ detail.teamSize }} 人</el-descriptions-item>
        <el-descriptions-item label="需要的服务">{{ detail.serviceNeeds || '-' }}</el-descriptions-item>
        <el-descriptions-item label="项目简介" :span="2">
          <span class="pre-wrap">{{ detail.projectIntro || '-' }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="申请账号">{{ detail.createByName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="申请时间">{{ detail.createTime }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <dict-tag :options="portal_apply_status" :value="detail.status" />
        </el-descriptions-item>
        <el-descriptions-item label="审核人">{{ detail.auditByName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="审核时间" :span="2">{{ detail.auditTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="审核意见" :span="2">{{ detail.auditRemark || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog v-model="auditDialog.visible" title="审核入驻申请" width="520px" append-to-body destroy-on-close>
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

<script setup name="PortalOpcApply" lang="ts">
import { auditPortalOpcApply, delPortalOpcApply, getPortalOpcApply, listPortalOpcApply } from '@/api/portal/opcApply';
import type { PortalOpcApplyAuditForm, PortalOpcApplyQuery, PortalOpcApplyVO } from '@/api/portal/opcApply/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useDialogState } from '@/hooks/dialog/useDialogState';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';

const { portal_apply_status, portal_opc_industry, portal_opc_settle_type, portal_opc_entity_type } = toRefs<any>(
  useDict('portal_apply_status', 'portal_opc_industry', 'portal_opc_settle_type', 'portal_opc_entity_type')
);

const applyList = ref<PortalOpcApplyVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const auditFormRef = ref<ElFormInstance>();
const auditing = ref(false);

const queryParams = ref<PortalOpcApplyQuery>({
  pageNum: 1,
  pageSize: 10,
  applicantName: '',
  contactPhone: '',
  projectName: '',
  industry: '',
  status: ''
});

const detail = ref<PortalOpcApplyVO>({} as PortalOpcApplyVO);
const auditForm = ref<PortalOpcApplyAuditForm>({ applyId: undefined, status: '1', auditRemark: '' });
const auditRules = {
  status: [{ required: true, message: '请选择审核结果', trigger: 'change' }]
};

const { ids, multiple, handleSelectionChange } = useTableSelection<PortalOpcApplyVO>(item => item.applyId);
const { dialog: detailDialog, openDialog: openDetailDialog } = useDialogState('入驻申请详情');
const { dialog: auditDialog, openDialog: openAuditDialog, closeDialog: closeAuditDialog } = useDialogState('审核入驻申请');

/** 查询申请列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listPortalOpcApply(queryParams.value);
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
const handleDetail = async (row: PortalOpcApplyVO) => {
  const { data } = await getPortalOpcApply(row.applyId);
  detail.value = data;
  openDetailDialog();
};

/** 打开审核 */
const handleAudit = (row: PortalOpcApplyVO) => {
  auditForm.value = { applyId: row.applyId, status: '1', auditRemark: '' };
  openAuditDialog();
};

/** 提交审核 */
const submitAudit = () => {
  auditFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      return;
    }
    auditing.value = true;
    try {
      const res: any = await auditPortalOpcApply(auditForm.value);
      // 后端返回的说明：审核结果已同步到 AI 平台申请中心，审核通过时按规则自动发券的结果
      modal.msgSuccess(res?.msg || '审核完成');
      closeAuditDialog();
      await getList();
    } finally {
      auditing.value = false;
    }
  });
};

/** 删除 */
const handleDelete = async (row?: Partial<PortalOpcApplyVO>) => {
  const applyIds = row?.applyId || ids.value;
  await modal.confirm('是否确认删除选中的入驻申请？');
  await delPortalOpcApply(applyIds);
  await getList();
  modal.msgSuccess('删除成功');
};

const route = useRoute();

onMounted(async () => {
  getList();
  // 从公共 AI 平台申请中心「去门户后台」过来：直接打开这一条（待审核的打开审核，其他打开详情）
  const id = route.query.id as string | undefined;
  if (id) {
    const { data } = await getPortalOpcApply(id);
    if (data) {
      data.status === '0' ? handleAudit(data) : handleDetail(data);
    }
  }
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.pre-wrap {
  white-space: pre-wrap;
  word-break: break-word;
}
</style>

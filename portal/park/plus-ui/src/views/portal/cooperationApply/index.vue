<template>
  <div class="p-2 app-container portal-cooperation-apply-page">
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
          <el-form-item label="合作类型" prop="coopType">
            <el-select v-model="queryParams.coopType" placeholder="全部" clearable>
              <el-option v-for="dict in portal_coop_type" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="单位名称" prop="orgName">
            <el-input v-model="queryParams.orgName" placeholder="请输入单位名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="联系电话" prop="contactPhone">
            <el-input v-model="queryParams.contactPhone" placeholder="请输入联系电话" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select v-model="queryParams.status" placeholder="全部" clearable>
              <el-option v-for="dict in portal_coop_status" :key="dict.value" :label="dict.label" :value="dict.value" />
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
            <span class="panel-kicker">Cooperation</span>
            <h3>合作申请</h3>
            <p>共 {{ total }} 条申请，来自门户「合作中心」的合作意向与需求帮助。</p>
          </div>
          <div class="toolbar-actions">
            <el-button
              v-hasPermi="['portal:cooperationApply:remove']"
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
        <el-table-column label="合作类型" align="center" prop="coopType" width="140">
          <template #default="scope">
            <dict-tag :options="portal_coop_type" :value="scope.row.coopType" />
          </template>
        </el-table-column>
        <el-table-column label="单位名称" prop="orgName" min-width="160" :show-overflow-tooltip="true" />
        <el-table-column label="联系人" align="center" prop="contactName" width="90" />
        <el-table-column label="联系电话" align="center" prop="contactPhone" width="130" />
        <el-table-column label="内容" prop="content" min-width="220" :show-overflow-tooltip="true" />
        <el-table-column label="状态" align="center" prop="status" width="90">
          <template #default="scope">
            <dict-tag :options="portal_coop_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="提交时间" align="center" prop="createTime" width="170" />
        <el-table-column label="操作" align="center" width="130" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="详情" placement="top">
              <el-button link type="primary" icon="View" @click="handleDetail(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.status === '0'" content="处理" placement="top">
              <el-button
                v-hasPermi="['portal:cooperationApply:audit']"
                link
                type="primary"
                icon="Stamp"
                @click="handleAudit(scope.row)"
              ></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button
                v-hasPermi="['portal:cooperationApply:remove']"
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

    <el-dialog v-model="detailDialog.visible" title="合作申请详情" width="720px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="合作类型">
          <dict-tag :options="portal_coop_type" :value="detail.coopType" />
        </el-descriptions-item>
        <el-descriptions-item label="单位名称">{{ detail.orgName }}</el-descriptions-item>
        <el-descriptions-item label="联系人">{{ detail.contactName }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ detail.contactPhone }}</el-descriptions-item>
        <el-descriptions-item label="电子邮箱" :span="2">{{ detail.email || '-' }}</el-descriptions-item>
        <el-descriptions-item label="合作内容" :span="2">
          <span class="pre-wrap">{{ detail.content || '-' }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="申请账号">{{ detail.createByName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="提交时间">{{ detail.createTime }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <dict-tag :options="portal_coop_status" :value="detail.status" />
        </el-descriptions-item>
        <el-descriptions-item label="处理人">{{ detail.auditByName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="处理时间" :span="2">{{ detail.auditTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="处理意见" :span="2">{{ detail.auditRemark || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog v-model="auditDialog.visible" title="处理合作申请" width="520px" append-to-body destroy-on-close>
      <el-form ref="auditFormRef" :model="auditForm" :rules="auditRules" label-width="80px">
        <el-form-item label="处理结果" prop="status">
          <el-radio-group v-model="auditForm.status">
            <el-radio value="1">已对接</el-radio>
            <el-radio value="2">已关闭</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="处理意见" prop="auditRemark">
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

<script setup name="PortalCooperationApply" lang="ts">
import {
  auditPortalCooperationApply,
  delPortalCooperationApply,
  getPortalCooperationApply,
  listPortalCooperationApply
} from '@/api/portal/cooperationApply';
import type {
  PortalCooperationApplyAuditForm,
  PortalCooperationApplyQuery,
  PortalCooperationApplyVO
} from '@/api/portal/cooperationApply/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useDialogState } from '@/hooks/dialog/useDialogState';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';

const { portal_coop_type, portal_coop_status } = toRefs<any>(useDict('portal_coop_type', 'portal_coop_status'));

const applyList = ref<PortalCooperationApplyVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const auditFormRef = ref<ElFormInstance>();
const auditing = ref(false);

const queryParams = ref<PortalCooperationApplyQuery>({
  pageNum: 1,
  pageSize: 10,
  coopType: '',
  orgName: '',
  contactPhone: '',
  status: ''
});

const detail = ref<PortalCooperationApplyVO>({} as PortalCooperationApplyVO);
const auditForm = ref<PortalCooperationApplyAuditForm>({ applyId: undefined, status: '1', auditRemark: '' });
const auditRules = {
  status: [{ required: true, message: '请选择处理结果', trigger: 'change' }]
};

const { ids, multiple, handleSelectionChange } = useTableSelection<PortalCooperationApplyVO>(item => item.applyId);
const { dialog: detailDialog, openDialog: openDetailDialog } = useDialogState('合作申请详情');
const { dialog: auditDialog, openDialog: openAuditDialog, closeDialog: closeAuditDialog } = useDialogState('处理合作申请');

/** 查询申请列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listPortalCooperationApply(queryParams.value);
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
const handleDetail = async (row: PortalCooperationApplyVO) => {
  const { data } = await getPortalCooperationApply(row.applyId);
  detail.value = data;
  openDetailDialog();
};

/** 打开处理 */
const handleAudit = (row: PortalCooperationApplyVO) => {
  auditForm.value = { applyId: row.applyId, status: '1', auditRemark: '' };
  openAuditDialog();
};

/** 提交处理 */
const submitAudit = () => {
  auditFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      return;
    }
    auditing.value = true;
    try {
      await auditPortalCooperationApply(auditForm.value);
      modal.msgSuccess('处理完成');
      closeAuditDialog();
      await getList();
    } finally {
      auditing.value = false;
    }
  });
};

/** 删除 */
const handleDelete = async (row?: Partial<PortalCooperationApplyVO>) => {
  const applyIds = row?.applyId || ids.value;
  await modal.confirm('是否确认删除选中的合作申请？');
  await delPortalCooperationApply(applyIds);
  await getList();
  modal.msgSuccess('删除成功');
};

const route = useRoute();

onMounted(async () => {
  getList();
  // 从申请中心「去处理」过来：直接打开这一条（待审核的打开审核，其他打开详情）
  const id = route.query.id as string | undefined;
  if (id) {
    const { data } = await getPortalCooperationApply(id);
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

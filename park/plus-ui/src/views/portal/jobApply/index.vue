<template>
  <div class="p-2 app-container portal-job-apply-page">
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
          <el-form-item label="需求 / 岗位" prop="jobTitle">
            <el-input v-model="queryParams.jobTitle" placeholder="请输入需求或需求 / 岗位" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="姓名" prop="name">
            <el-input v-model="queryParams.name" placeholder="请输入姓名" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="queryParams.phone" placeholder="请输入手机号" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select v-model="queryParams.status" placeholder="全部" clearable>
              <el-option v-for="dict in portal_job_apply_status" :key="dict.value" :label="dict.label" :value="dict.value" />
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
            <span class="panel-kicker">Job Applications</span>
            <h3>承接报名</h3>
            <p>共 {{ total }} 条，来自门户「供需大厅」。承接需求的报名人均为已入驻 OPC；人才招聘的投递不限。</p>
          </div>
          <div class="toolbar-actions">
            <el-button
              v-hasPermi="['portal:jobApply:remove']"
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
        <el-table-column label="需求 / 岗位" prop="jobTitle" min-width="190" :show-overflow-tooltip="true" />
        <el-table-column label="企业" prop="company" min-width="150" :show-overflow-tooltip="true" />
        <el-table-column label="姓名" align="center" prop="name" width="90" />
        <el-table-column label="手机号" align="center" prop="phone" width="130" />
        <el-table-column label="学历" align="center" prop="education" width="70" />
        <el-table-column label="院校" prop="school" min-width="130" :show-overflow-tooltip="true" />
        <el-table-column label="状态" align="center" prop="status" width="100">
          <template #default="scope">
            <dict-tag :options="portal_job_apply_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="投递时间" align="center" prop="createTime" width="170" />
        <el-table-column label="操作" align="center" width="130" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="详情" placement="top">
              <el-button link type="primary" icon="View" @click="handleDetail(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.status === '0'" content="处理" placement="top">
              <el-button v-hasPermi="['portal:jobApply:audit']" link type="primary" icon="Stamp" @click="handleAudit(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button v-hasPermi="['portal:jobApply:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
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

    <el-dialog v-model="detailDialog.visible" title="投递详情" width="720px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="需求 / 岗位" :span="2">{{ detail.jobTitle }}</el-descriptions-item>
        <el-descriptions-item label="企业" :span="2">{{ detail.company }}</el-descriptions-item>
        <el-descriptions-item label="姓名">{{ detail.name }}</el-descriptions-item>
        <el-descriptions-item label="手机号">{{ detail.phone }}</el-descriptions-item>
        <el-descriptions-item label="电子邮箱">{{ detail.email || '-' }}</el-descriptions-item>
        <el-descriptions-item label="学历">{{ detail.education || '-' }}</el-descriptions-item>
        <el-descriptions-item label="毕业院校">{{ detail.school || '-' }}</el-descriptions-item>
        <el-descriptions-item label="专业">{{ detail.major || '-' }}</el-descriptions-item>
        <el-descriptions-item label="毕业年份">{{ detail.graduationYear || '-' }}</el-descriptions-item>
        <el-descriptions-item label="简历链接">
          <el-link v-if="detail.resumeUrl" :href="detail.resumeUrl" target="_blank" type="primary">打开链接</el-link>
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="承接方案 / 简介" :span="2">
          <span class="pre-wrap">{{ detail.selfIntro || '-' }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="投递账号">{{ detail.createByName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="投递时间">{{ detail.createTime }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <dict-tag :options="portal_job_apply_status" :value="detail.status" />
        </el-descriptions-item>
        <el-descriptions-item label="处理人">{{ detail.auditByName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="处理时间" :span="2">{{ detail.auditTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="反馈意见" :span="2">{{ detail.auditRemark || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog v-model="auditDialog.visible" title="处理投递" width="520px" append-to-body destroy-on-close>
      <el-form ref="auditFormRef" :model="auditForm" :rules="auditRules" label-width="80px">
        <el-form-item label="处理结果" prop="status">
          <el-radio-group v-model="auditForm.status">
            <el-radio value="1">选定承接 / 录用</el-radio>
            <el-radio value="2">未入选</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="反馈意见" prop="auditRemark">
          <el-input v-model="auditForm.auditRemark" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="会展示给投递人，例如面试安排" />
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

<script setup name="PortalJobApply" lang="ts">
import { auditPortalJobApply, delPortalJobApply, getPortalJobApply, listPortalJobApply } from '@/api/portal/jobApply';
import type { PortalJobApplyAuditForm, PortalJobApplyQuery, PortalJobApplyVO } from '@/api/portal/jobApply/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useDialogState } from '@/hooks/dialog/useDialogState';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';

const { portal_job_apply_status } = toRefs<any>(useDict('portal_job_apply_status'));

const applyList = ref<PortalJobApplyVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const auditFormRef = ref<ElFormInstance>();
const auditing = ref(false);

const queryParams = ref<PortalJobApplyQuery>({
  pageNum: 1,
  pageSize: 10,
  jobTitle: '',
  name: '',
  phone: '',
  status: ''
});

const detail = ref<PortalJobApplyVO>({} as PortalJobApplyVO);
const auditForm = ref<PortalJobApplyAuditForm>({ applyId: undefined, status: '1', auditRemark: '' });
const auditRules = {
  status: [{ required: true, message: '请选择处理结果', trigger: 'change' }]
};

const { ids, multiple, handleSelectionChange } = useTableSelection<PortalJobApplyVO>(item => item.applyId);
const { dialog: detailDialog, openDialog: openDetailDialog } = useDialogState('投递详情');
const { dialog: auditDialog, openDialog: openAuditDialog, closeDialog: closeAuditDialog } = useDialogState('处理投递');

/** 查询投递列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listPortalJobApply(queryParams.value);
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
const handleDetail = async (row: PortalJobApplyVO) => {
  const { data } = await getPortalJobApply(row.applyId);
  detail.value = data;
  openDetailDialog();
};

/** 打开处理 */
const handleAudit = (row: PortalJobApplyVO) => {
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
      await auditPortalJobApply(auditForm.value);
      modal.msgSuccess('处理完成');
      closeAuditDialog();
      await getList();
    } finally {
      auditing.value = false;
    }
  });
};

/** 删除 */
const handleDelete = async (row?: Partial<PortalJobApplyVO>) => {
  const applyIds = row?.applyId || ids.value;
  await modal.confirm('是否确认删除选中的投递记录？');
  await delPortalJobApply(applyIds);
  await getList();
  modal.msgSuccess('删除成功');
};

onMounted(() => {
  getList();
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

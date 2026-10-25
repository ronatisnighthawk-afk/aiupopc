<template>
  <div class="p-2 app-container portal-job-page">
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
          <el-form-item label="需求名称" prop="title">
            <el-input v-model="queryParams.title" placeholder="请输入需求名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="发布方" prop="company">
            <el-input v-model="queryParams.company" placeholder="请输入发布方" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="产业方向" prop="track">
            <el-select v-model="queryParams.track" placeholder="全部" clearable>
              <el-option v-for="dict in portal_student_track" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="审核" prop="auditStatus">
            <el-select v-model="queryParams.auditStatus" placeholder="全部" clearable>
              <el-option v-for="dict in portal_apply_status" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="类型" prop="jobType">
            <el-select v-model="queryParams.jobType" placeholder="全部" clearable>
              <el-option v-for="dict in portal_job_type" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select v-model="queryParams.status" placeholder="全部" clearable>
              <el-option v-for="dict in portal_publish_status" :key="dict.value" :label="dict.label" :value="dict.value" />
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
            <span class="panel-kicker">Task Square</span>
            <h3>需求管理</h3>
            <p>共 {{ total }} 条。上架且审核通过的需求显示在门户首页和「供需大厅」；门户用户发布的需求先进入待审核，排在最前面。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['portal:job:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
            <el-button v-hasPermi="['portal:job:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">
              修改
            </el-button>
            <el-button v-hasPermi="['portal:job:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">
              删除
            </el-button>
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="jobList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="需求名称" prop="title" min-width="220" :show-overflow-tooltip="true" />
        <el-table-column label="发布方" prop="company" min-width="150" :show-overflow-tooltip="true" />
        <el-table-column label="来源" align="center" width="120" :show-overflow-tooltip="true">
          <template #default="scope">
            <span v-if="scope.row.publisherId">门户 · {{ scope.row.publisherName || '用户' }}</span>
            <span v-else class="muted">后台录入</span>
          </template>
        </el-table-column>
        <el-table-column label="审核" align="center" prop="auditStatus" width="90">
          <template #default="scope">
            <dict-tag :options="portal_apply_status" :value="scope.row.auditStatus" />
          </template>
        </el-table-column>
        <el-table-column label="类型" align="center" prop="jobType" width="100">
          <template #default="scope">
            <dict-tag :options="portal_job_type" :value="scope.row.jobType" />
          </template>
        </el-table-column>
        <el-table-column label="产业方向" align="center" prop="track" width="120">
          <template #default="scope">
            <dict-tag v-if="scope.row.track" :options="portal_student_track" :value="scope.row.track" />
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>
        <el-table-column label="报酬" align="center" prop="salary" width="120" />
        <el-table-column label="截止" align="center" prop="deadline" width="110" />
        <el-table-column label="推荐" align="center" prop="isRecommend" width="70">
          <template #default="scope">
            <dict-tag :options="sys_yes_no" :value="scope.row.isRecommend" />
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" prop="status" width="80">
          <template #default="scope">
            <dict-tag :options="portal_publish_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="浏览" align="center" prop="viewCount" width="70" />
        <el-table-column label="发布时间" align="center" prop="publishTime" width="170" />
        <el-table-column label="操作" align="center" width="140" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip v-if="scope.row.auditStatus === '0'" content="审核" placement="top">
              <el-button v-hasPermi="['portal:job:audit']" link type="primary" icon="Stamp" @click="handleAudit(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip content="修改" placement="top">
              <el-button v-hasPermi="['portal:job:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button v-hasPermi="['portal:job:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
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

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="900px" append-to-body destroy-on-close @closed="reset">
      <el-form ref="jobFormRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="24">
            <el-form-item label="需求名称" prop="title">
              <el-input v-model="form.title" placeholder="需求、实习或岗位名称" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发布方" prop="company">
              <el-input v-model="form.company" placeholder="企业、学院、社团或个人" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="交付方式" prop="city">
              <el-input v-model="form.city" placeholder="如：线上交付、园区现场" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="类型" prop="jobType">
              <el-select v-model="form.jobType" placeholder="请选择">
                <el-option v-for="dict in portal_job_type" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="方向" prop="category">
              <el-select v-model="form.category" placeholder="请选择">
                <el-option v-for="dict in portal_job_category" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="报酬" prop="salary">
              <el-input v-model="form.salary" placeholder="如：按项目结算、800 元/条" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="产业方向" prop="track">
              <el-select v-model="form.track" placeholder="请选择" clearable>
                <el-option v-for="dict in portal_student_track" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="报名截止" prop="deadline">
              <el-date-picker v-model="form.deadline" type="date" value-format="YYYY-MM-DD" placeholder="不填表示长期有效" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="联系方式" prop="contactInfo">
              <el-input v-model="form.contactInfo" placeholder="发布方联系方式，只在后台展示" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="需求人数" prop="headcount">
              <el-input-number v-model="form.headcount" :min="1" :max="9999" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学历要求" prop="education">
              <el-input v-model="form.education" placeholder="如：本科、不限" maxlength="20" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="经验要求" prop="experience">
              <el-input v-model="form.experience" placeholder="如：1-3年、经验不限" maxlength="20" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="标签" prop="tags">
              <el-input v-model="form.tags" placeholder="多个标签用逗号分隔，如：大模型,智能体" maxlength="255" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发布时间" prop="publishTime">
              <el-date-picker
                v-model="form.publishTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="不填则为当前时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序" prop="sort">
              <el-input-number v-model="form.sort" :min="0" :max="9999" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="首页推荐">
              <el-radio-group v-model="form.isRecommend">
                <el-radio v-for="dict in sys_yes_no" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio v-for="dict in portal_publish_status" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="需求描述">
              <editor v-model="form.description" :min-height="240" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="closeDialog">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <el-dialog v-model="auditDialog.visible" title="审核需求" width="720px" append-to-body destroy-on-close>
      <el-descriptions :column="2" border class="audit-info">
        <el-descriptions-item label="需求名称" :span="2">{{ auditTarget.title }}</el-descriptions-item>
        <el-descriptions-item label="发布方">{{ auditTarget.company }}</el-descriptions-item>
        <el-descriptions-item label="发布账号">{{ auditTarget.publisherName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="联系方式">{{ auditTarget.contactInfo || '-' }}</el-descriptions-item>
        <el-descriptions-item label="类型">
          <dict-tag :options="portal_job_type" :value="auditTarget.jobType" />
        </el-descriptions-item>
        <el-descriptions-item label="报酬">{{ auditTarget.salary || '-' }}</el-descriptions-item>
        <el-descriptions-item label="报名截止">{{ auditTarget.deadline || '长期' }}</el-descriptions-item>
        <el-descriptions-item label="需求描述" :span="2">
          <div class="audit-desc" v-html="auditTarget.description"></div>
        </el-descriptions-item>
      </el-descriptions>
      <el-form ref="auditFormRef" :model="auditForm" :rules="auditRules" label-width="80px">
        <el-form-item label="审核结果" prop="status">
          <el-radio-group v-model="auditForm.status">
            <el-radio value="1">通过并上架</el-radio>
            <el-radio value="2">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审核意见" prop="auditRemark">
          <el-input
            v-model="auditForm.auditRemark"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            :placeholder="auditForm.status === '2' ? '驳回必填，会展示给发布方' : '可选'"
          />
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

<script setup name="PortalJob" lang="ts">
import { addPortalJob, auditPortalJob, delPortalJob, getPortalJob, listPortalJob, updatePortalJob } from '@/api/portal/job';
import type { PortalJobAuditForm, PortalJobForm, PortalJobQuery, PortalJobVO } from '@/api/portal/job/types';
import { useDialogState } from '@/hooks/dialog/useDialogState';
import { useLoading } from '@/hooks/async/useLoading';
import { useFormDialog } from '@/hooks/dialog/useFormDialog';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';

const { portal_job_type, portal_job_category, portal_publish_status, sys_yes_no, portal_student_track, portal_apply_status } =
  toRefs<any>(
    useDict('portal_job_type', 'portal_job_category', 'portal_publish_status', 'sys_yes_no', 'portal_student_track', 'portal_apply_status')
  );

const jobList = ref<PortalJobVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const jobFormRef = ref<ElFormInstance>();

const initFormData: PortalJobForm = {
  jobId: undefined,
  title: '',
  company: '',
  city: '线上交付',
  jobType: '3',
  category: '9',
  track: undefined,
  deadline: undefined,
  contactInfo: '',
  salary: '',
  education: '',
  experience: '',
  headcount: undefined,
  tags: '',
  description: '',
  isRecommend: 'N',
  sort: 0,
  publishTime: undefined,
  status: '0',
  remark: ''
};

const data = reactive<PageData<PortalJobForm, PortalJobQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    title: '',
    company: '',
    jobType: '',
    track: '',
    status: '',
    auditStatus: ''
  },
  rules: {
    title: [{ required: true, message: '需求名称不能为空', trigger: 'blur' }],
    company: [{ required: true, message: '发布方不能为空', trigger: 'blur' }],
    jobType: [{ required: true, message: '请选择类型', trigger: 'change' }]
  }
});

const { queryParams, form, rules } = toRefs(data);
const { ids, single, multiple, handleSelectionChange } = useTableSelection<PortalJobVO>(item => item.jobId);
const {
  dialog,
  resetForm: reset,
  openDialog,
  showDialog,
  closeDialog
} = useFormDialog({
  form,
  formRef: jobFormRef,
  initialFormData: initFormData
});

const auditFormRef = ref<ElFormInstance>();
const auditing = ref(false);
const auditTarget = ref<PortalJobVO>({} as PortalJobVO);
const auditForm = ref<PortalJobAuditForm>({ jobId: undefined, status: '1', auditRemark: '' });
const auditRules = {
  status: [{ required: true, message: '请选择审核结果', trigger: 'change' }],
  auditRemark: [
    {
      validator: (_rule: unknown, value: string, callback: (error?: Error) => void) => {
        callback(auditForm.value.status === '2' && !value?.trim() ? new Error('驳回时请写明原因') : undefined);
      },
      trigger: 'blur'
    }
  ]
};
const { dialog: auditDialog, openDialog: openAuditDialog, closeDialog: closeAuditDialog } = useDialogState('审核需求');

/** 打开审核：拉一次详情，列表里没有描述 */
const handleAudit = async (row: PortalJobVO) => {
  const { data } = await getPortalJob(row.jobId);
  auditTarget.value = data;
  auditForm.value = { jobId: row.jobId, status: '1', auditRemark: '' };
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
      await auditPortalJob(auditForm.value);
      modal.msgSuccess(auditForm.value.status === '1' ? '已通过，需求已上架' : '已驳回');
      closeAuditDialog();
      await getList();
    } finally {
      auditing.value = false;
    }
  });
};

/** 查询需求列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listPortalJob(queryParams.value);
    jobList.value = res.data?.rows;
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

/** 新增 */
const handleAdd = () => {
  openDialog('新增需求');
};

/** 修改 */
const handleUpdate = async (row?: Partial<PortalJobVO>) => {
  reset();
  const jobId = row?.jobId || ids.value[0];
  const { data } = await getPortalJob(jobId);
  Object.assign(form.value, data);
  showDialog('修改需求');
};

/** 提交 */
const submitForm = () => {
  jobFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      return;
    }
    form.value.jobId ? await updatePortalJob(form.value) : await addPortalJob(form.value);
    modal.msgSuccess('操作成功');
    closeDialog();
    await getList();
  });
};

/** 删除 */
const handleDelete = async (row?: Partial<PortalJobVO>) => {
  const jobIds = row?.jobId || ids.value;
  await modal.confirm('是否确认删除选中的需求？');
  await delPortalJob(jobIds);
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

.muted {
  color: var(--el-text-color-secondary);
}

.audit-info {
  margin-bottom: 18px;
}

.audit-desc {
  max-height: 220px;
  overflow: auto;
  line-height: 1.7;
}
</style>

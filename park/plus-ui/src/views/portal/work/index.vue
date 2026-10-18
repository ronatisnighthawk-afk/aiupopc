<template>
  <div class="p-2 app-container portal-work-page">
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
          <el-form-item label="作品名称" prop="title">
            <el-input v-model="queryParams.title" placeholder="请输入作品名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="类型" prop="workType">
            <el-select v-model="queryParams.workType" placeholder="全部" clearable>
              <el-option v-for="dict in portal_work_type" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="方向" prop="track">
            <el-select v-model="queryParams.track" placeholder="全部" clearable>
              <el-option v-for="dict in portal_student_track" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态" prop="auditStatus">
            <el-select v-model="queryParams.auditStatus" placeholder="全部" clearable>
              <el-option v-for="dict in portal_work_status" :key="dict.value" :label="dict.label" :value="dict.value" />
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
            <span class="panel-kicker">Portfolio Review</span>
            <h3>作品审核</h3>
            <p>共 {{ total }} 件。审核时打开作品链接看一眼：内容是否本人作品、是否合规、链接是否可用。待审核的排在最前面。</p>
          </div>
          <div class="toolbar-actions">
            <el-button
              v-hasPermi="['portal:work:remove']"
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

      <el-table v-loading="loading" border class="data-table" :data="workList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="作品名称" prop="title" min-width="200" :show-overflow-tooltip="true" />
        <el-table-column label="作者" align="center" min-width="130">
          <template #default="scope">
            {{ scope.row.authorName }}
            <el-tag v-if="scope.row.authorVerified" type="success" size="small" effect="plain">已认证</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="类型" align="center" prop="workType" width="110">
          <template #default="scope">
            <dict-tag :options="portal_work_type" :value="scope.row.workType" />
          </template>
        </el-table-column>
        <el-table-column label="方向" align="center" prop="track" width="120">
          <template #default="scope">
            <dict-tag v-if="scope.row.track" :options="portal_student_track" :value="scope.row.track" />
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>
        <el-table-column label="链接" align="center" width="80">
          <template #default="scope">
            <el-link :href="scope.row.linkUrl" target="_blank" rel="noopener noreferrer" type="primary">打开</el-link>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" prop="auditStatus" width="90">
          <template #default="scope">
            <dict-tag :options="portal_work_status" :value="scope.row.auditStatus" />
          </template>
        </el-table-column>
        <el-table-column label="浏览" align="center" prop="viewCount" width="70" />
        <el-table-column label="更新时间" align="center" prop="updateTime" width="170" />
        <el-table-column label="操作" align="center" width="140" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="详情" placement="top">
              <el-button link type="primary" icon="View" @click="handleDetail(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.auditStatus === '0'" content="审核" placement="top">
              <el-button v-hasPermi="['portal:work:audit']" link type="primary" icon="Stamp" @click="handleAudit(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.auditStatus === '1'" content="下架" placement="top">
              <el-button v-hasPermi="['portal:work:audit']" link type="warning" icon="Bottom" @click="handleAudit(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button v-hasPermi="['portal:work:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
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

    <el-dialog v-model="detailDialog.visible" title="作品详情" width="720px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="作品名称" :span="2">{{ detail.title }}</el-descriptions-item>
        <el-descriptions-item label="作者">
          {{ detail.authorName }}
          <el-tag v-if="detail.authorVerified" type="success" size="small" effect="plain">已认证</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="类型">
          <dict-tag :options="portal_work_type" :value="detail.workType" />
        </el-descriptions-item>
        <el-descriptions-item label="方向">
          <dict-tag v-if="detail.track" :options="portal_student_track" :value="detail.track" />
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="标签">{{ detail.tags || '-' }}</el-descriptions-item>
        <el-descriptions-item label="作品链接" :span="2">
          <el-link :href="detail.linkUrl" target="_blank" rel="noopener noreferrer" type="primary">{{ detail.linkUrl }}</el-link>
        </el-descriptions-item>
        <el-descriptions-item label="作品说明" :span="2">
          <div class="pre-wrap">{{ detail.description || '-' }}</div>
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <dict-tag :options="portal_work_status" :value="detail.auditStatus" />
        </el-descriptions-item>
        <el-descriptions-item label="浏览">{{ detail.viewCount || 0 }}</el-descriptions-item>
        <el-descriptions-item label="审核人">{{ detail.auditByName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="审核时间">{{ detail.auditTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="审核意见" :span="2">{{ detail.auditRemark || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog v-model="auditDialog.visible" :title="takingDown ? '下架作品' : '审核作品'" width="560px" append-to-body destroy-on-close>
      <el-alert type="info" :closable="false" show-icon class="audit-tip">
        <template #title>
          「{{ auditTarget.title }}」
          <el-link :href="auditTarget.linkUrl" target="_blank" rel="noopener noreferrer" type="primary">打开作品链接</el-link>
        </template>
      </el-alert>
      <el-form ref="auditFormRef" :model="auditForm" :rules="auditRules" label-width="80px">
        <el-form-item v-if="!takingDown" label="审核结果" prop="status">
          <el-radio-group v-model="auditForm.status">
            <el-radio value="1">通过</el-radio>
            <el-radio value="2">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="takingDown ? '下架原因' : '审核意见'" prop="auditRemark">
          <el-input
            v-model="auditForm.auditRemark"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            :placeholder="auditForm.status === '1' ? '可选' : '必填，作者会看到，例如：链接打不开 / 内容与说明不符'"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button :type="takingDown ? 'warning' : 'primary'" :loading="auditing" @click="submitAudit">确 定</el-button>
          <el-button @click="closeAuditDialog">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="PortalWork" lang="ts">
import { auditPortalWork, delPortalWork, getPortalWork, listPortalWork } from '@/api/portal/work';
import type { PortalWorkAuditForm, PortalWorkQuery, PortalWorkVO } from '@/api/portal/work/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useDialogState } from '@/hooks/dialog/useDialogState';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';

const { portal_work_type, portal_work_status, portal_student_track } = toRefs<any>(
  useDict('portal_work_type', 'portal_work_status', 'portal_student_track')
);

const workList = ref<PortalWorkVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const auditFormRef = ref<ElFormInstance>();
const auditing = ref(false);

const queryParams = ref<PortalWorkQuery>({
  pageNum: 1,
  pageSize: 10,
  title: '',
  workType: '',
  track: '',
  auditStatus: ''
});

const detail = ref<PortalWorkVO>({} as PortalWorkVO);
const auditTarget = ref<PortalWorkVO>({} as PortalWorkVO);
const auditForm = ref<PortalWorkAuditForm>({ workId: undefined, status: '1', auditRemark: '' });
/** 对已通过的作品只能下架 */
const takingDown = computed(() => auditForm.value.status === '3');
const auditRules = {
  status: [{ required: true, message: '请选择审核结果', trigger: 'change' }],
  auditRemark: [
    {
      validator: (_rule: unknown, value: string, callback: (error?: Error) => void) => {
        callback(auditForm.value.status !== '1' && !value?.trim() ? new Error('请写明原因，作者会看到') : undefined);
      },
      trigger: 'blur'
    }
  ]
};

const { ids, multiple, handleSelectionChange } = useTableSelection<PortalWorkVO>(item => item.workId);
const { dialog: detailDialog, openDialog: openDetailDialog } = useDialogState('作品详情');
const { dialog: auditDialog, openDialog: openAuditDialog, closeDialog: closeAuditDialog } = useDialogState('审核作品');

/** 查询作品列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listPortalWork(queryParams.value);
    workList.value = res.data?.rows;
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
const handleDetail = async (row: PortalWorkVO) => {
  const { data } = await getPortalWork(row.workId);
  detail.value = data;
  openDetailDialog();
};

/** 审核（待审核）或下架（已通过） */
const handleAudit = (row: PortalWorkVO) => {
  auditTarget.value = row;
  auditForm.value = { workId: row.workId, status: row.auditStatus === '1' ? '3' : '1', auditRemark: '' };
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
      await auditPortalWork(auditForm.value);
      modal.msgSuccess({ '1': '已通过，作品已公开', '2': '已驳回', '3': '已下架' }[auditForm.value.status]);
      closeAuditDialog();
      await getList();
    } finally {
      auditing.value = false;
    }
  });
};

/** 删除 */
const handleDelete = async (row?: Partial<PortalWorkVO>) => {
  const workIds = row?.workId || ids.value;
  await modal.confirm('是否确认删除选中的作品？删除后作者那边也会消失。');
  await delPortalWork(workIds);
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

.pre-wrap {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.7;
}

.audit-tip {
  margin-bottom: 18px;
}
</style>

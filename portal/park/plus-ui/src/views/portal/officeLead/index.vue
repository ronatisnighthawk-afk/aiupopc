<template>
  <div class="p-2 app-container portal-office-lead-page">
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
          <el-form-item label="产品" prop="productName">
            <el-input v-model="queryParams.productName" placeholder="产品名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="单位名称" prop="companyName">
            <el-input v-model="queryParams.companyName" placeholder="请输入单位名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="联系电话" prop="contactPhone">
            <el-input v-model="queryParams.contactPhone" placeholder="请输入联系电话" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="推广渠道" prop="refCode">
            <el-input v-model="queryParams.refCode" placeholder="渠道编码" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="类型" prop="leadType">
            <el-select v-model="queryParams.leadType" placeholder="全部" clearable>
              <el-option v-for="dict in portal_office_lead_type" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select v-model="queryParams.status" placeholder="全部" clearable>
              <el-option v-for="dict in portal_office_lead_status" :key="dict.value" :label="dict.label" :value="dict.value" />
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
            <span class="panel-kicker">Office Leads</span>
            <h3>咨询线索</h3>
            <p>共 {{ total }} 条线索，来自门户「AI 办公」的试用申请和采购咨询；带推广链接进来的会记下渠道。</p>
          </div>
          <div class="toolbar-actions">
            <el-button
              v-hasPermi="['portal:officeLead:remove']"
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

      <el-table v-loading="loading" border class="data-table" :data="leadList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="产品" prop="productName" min-width="120" :show-overflow-tooltip="true" />
        <el-table-column label="类型" align="center" prop="leadType" width="90">
          <template #default="scope">
            <dict-tag :options="portal_office_lead_type" :value="scope.row.leadType" />
          </template>
        </el-table-column>
        <el-table-column label="单位名称" prop="companyName" min-width="160" :show-overflow-tooltip="true" />
        <el-table-column label="联系人" align="center" prop="contactName" width="90" />
        <el-table-column label="联系电话" align="center" prop="contactPhone" width="130" />
        <el-table-column label="人数" align="center" prop="seats" width="70" />
        <el-table-column label="推广渠道" align="center" min-width="110" :show-overflow-tooltip="true">
          <template #default="scope">
            <span v-if="scope.row.refCode">{{ scope.row.refName || scope.row.refCode }}</span>
            <span v-else class="sub-text">自然流量</span>
          </template>
        </el-table-column>
        <el-table-column label="来源站点" align="center" prop="sourceHost" min-width="130" :show-overflow-tooltip="true">
          <template #default="scope">{{ scope.row.sourceHost || '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" align="center" prop="status" width="90">
          <template #default="scope">
            <dict-tag :options="portal_office_lead_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="提交时间" align="center" prop="createTime" width="170" />
        <el-table-column label="操作" align="center" width="130" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="详情" placement="top">
              <el-button link type="primary" icon="View" @click="handleDetail(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip content="跟进" placement="top">
              <el-button
                v-hasPermi="['portal:officeLead:follow']"
                link
                type="primary"
                icon="ChatLineSquare"
                @click="handleFollow(scope.row)"
              ></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button
                v-hasPermi="['portal:officeLead:remove']"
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

    <el-dialog v-model="detailDialog.visible" title="线索详情" width="720px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="产品">{{ detail.productName }}</el-descriptions-item>
        <el-descriptions-item label="类型">
          <dict-tag :options="portal_office_lead_type" :value="detail.leadType" />
        </el-descriptions-item>
        <el-descriptions-item label="单位名称" :span="2">{{ detail.companyName }}</el-descriptions-item>
        <el-descriptions-item label="联系人">{{ detail.contactName }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ detail.contactPhone }}</el-descriptions-item>
        <el-descriptions-item label="预计人数">{{ detail.seats ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="推广渠道">
          {{ detail.refCode ? `${detail.refName || ''}（${detail.refCode}）` : '自然流量' }}
        </el-descriptions-item>
        <el-descriptions-item label="来源站点" :span="2">{{ detail.sourceHost || '-' }}</el-descriptions-item>
        <el-descriptions-item label="需求说明" :span="2">{{ detail.message || '-' }}</el-descriptions-item>
        <el-descriptions-item label="提交账号">{{ detail.createByName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="提交时间">{{ detail.createTime }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <dict-tag :options="portal_office_lead_status" :value="detail.status" />
        </el-descriptions-item>
        <el-descriptions-item label="最近跟进">
          {{ detail.followTime ? `${detail.followByName || ''} ${detail.followTime}` : '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="跟进记录" :span="2">
          <div class="follow-log">{{ detail.followNote || '-' }}</div>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog v-model="followDialog.visible" title="跟进线索" width="520px" append-to-body destroy-on-close>
      <el-form ref="followFormRef" :model="followForm" :rules="followRules" label-width="80px">
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="followForm.status">
            <el-radio v-for="dict in portal_office_lead_status" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="跟进说明" prop="note">
          <el-input
            v-model="followForm.note"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="如：已电话联系，约下周演示；会追加到跟进记录，用户看不到"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="following" @click="submitFollow">确 定</el-button>
          <el-button @click="closeFollowDialog">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="PortalOfficeLead" lang="ts">
import {
  delPortalOfficeLead,
  followPortalOfficeLead,
  getPortalOfficeLead,
  listPortalOfficeLead
} from '@/api/portal/officeLead';
import type {
  PortalOfficeLeadFollowForm,
  PortalOfficeLeadQuery,
  PortalOfficeLeadVO
} from '@/api/portal/officeLead/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useDialogState } from '@/hooks/dialog/useDialogState';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';

const { portal_office_lead_type, portal_office_lead_status } = toRefs<any>(
  useDict('portal_office_lead_type', 'portal_office_lead_status')
);

const route = useRoute();
const leadList = ref<PortalOfficeLeadVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const followFormRef = ref<ElFormInstance>();
const following = ref(false);

const queryParams = ref<PortalOfficeLeadQuery>({
  pageNum: 1,
  pageSize: 10,
  productName: '',
  leadType: '',
  companyName: '',
  contactPhone: '',
  // 从「推广渠道」页点线索数跳过来时带上渠道编码
  refCode: (route.query.refCode as string) || '',
  status: ''
});

const detail = ref<PortalOfficeLeadVO>({} as PortalOfficeLeadVO);
const followForm = ref<PortalOfficeLeadFollowForm>({ leadId: undefined, status: '1', note: '' });
const followRules = {
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
};

const { ids, multiple, handleSelectionChange } = useTableSelection<PortalOfficeLeadVO>(item => item.leadId);
const { dialog: detailDialog, openDialog: openDetailDialog } = useDialogState('线索详情');
const { dialog: followDialog, openDialog: openFollowDialog, closeDialog: closeFollowDialog } = useDialogState('跟进线索');

/** 查询线索列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listPortalOfficeLead(queryParams.value);
    leadList.value = res.data?.rows;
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
const handleDetail = async (row: PortalOfficeLeadVO) => {
  const { data } = await getPortalOfficeLead(row.leadId);
  detail.value = data;
  openDetailDialog();
};

/** 打开跟进：新线索默认改成跟进中 */
const handleFollow = (row: PortalOfficeLeadVO) => {
  followForm.value = { leadId: row.leadId, status: row.status === '0' ? '1' : row.status, note: '' };
  openFollowDialog();
};

/** 提交跟进 */
const submitFollow = () => {
  followFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      return;
    }
    following.value = true;
    try {
      await followPortalOfficeLead(followForm.value);
      modal.msgSuccess('已记录');
      closeFollowDialog();
      await getList();
    } finally {
      following.value = false;
    }
  });
};

/** 删除 */
const handleDelete = async (row?: Partial<PortalOfficeLeadVO>) => {
  const leadIds = row?.leadId || ids.value;
  await modal.confirm('是否确认删除选中的线索？');
  await delPortalOfficeLead(leadIds);
  await getList();
  modal.msgSuccess('删除成功');
};

onMounted(async () => {
  getList();
  // 从申请中心「去处理」过来：直接打开这条线索的跟进
  const id = route.query.id as string | undefined;
  if (id) {
    const { data } = await getPortalOfficeLead(id);
    if (data) {
      handleFollow(data);
    }
  }
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.sub-text {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.follow-log {
  white-space: pre-wrap;
  line-height: 1.7;
}
</style>

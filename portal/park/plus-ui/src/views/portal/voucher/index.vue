<template>
  <div class="p-2 app-container portal-voucher-page">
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
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="queryParams.phone" placeholder="持券人手机号" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="券种" prop="voucherType">
            <el-select v-model="queryParams.voucherType" placeholder="全部" clearable>
              <el-option v-for="dict in portal_voucher_type" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select v-model="queryParams.status" placeholder="全部" clearable>
              <el-option v-for="dict in portal_voucher_status" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="记入版本" prop="edition">
            <el-select v-model="queryParams.edition" placeholder="全部" clearable>
              <el-option v-for="dict in portal_voucher_edition" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="发放方式" prop="source">
            <el-select v-model="queryParams.source" placeholder="全部" clearable>
              <el-option label="审核通过自动发放" value="auto" />
              <el-option label="批量发放" value="batch" />
            </el-select>
          </el-form-item>
          <el-form-item label="批次号" prop="batchNo">
            <el-input v-model="queryParams.batchNo" placeholder="批量发放的批次号" clearable @keyup.enter="handleQuery" />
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
            <span class="panel-kicker">Vouchers</span>
            <h3>券记录</h3>
            <p>
              共 {{ total }} 张。模型券的剩余按用量「先到期先扣」算出来，每小时记一次账；到期没用完的作废，模型券回收 min(券剩余, 当前余额)。
              作废的金额计入券补报表。
            </p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['portal:voucher:expire']" type="warning" plain icon="Timer" :loading="running" @click="runExpire">立即记账与到期处理</el-button>
            <el-button v-hasPermi="['portal:voucher:export']" type="success" plain icon="Download" @click="handleExport">导出</el-button>
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="vouchers">
        <el-table-column label="持券人" min-width="140" :show-overflow-tooltip="true">
          <template #default="scope">
            <div>{{ scope.row.userName || '-' }}</div>
            <div class="sub-text">{{ scope.row.phone || scope.row.userId }}</div>
          </template>
        </el-table-column>
        <el-table-column label="券" min-width="160" :show-overflow-tooltip="true">
          <template #default="scope">
            <dict-tag :options="portal_voucher_type" :value="scope.row.voucherType" class="inline-tag" />
            {{ scope.row.voucherName }}
          </template>
        </el-table-column>
        <el-table-column label="面值(元)" align="center" prop="amount" width="95" />
        <el-table-column label="剩余(元)" align="center" width="95">
          <template #default="scope">{{ money(scope.row.remainAmount) }}</template>
        </el-table-column>
        <el-table-column label="状态" align="center" width="90">
          <template #default="scope">
            <dict-tag :options="portal_voucher_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="到期时间" align="center" prop="expireTime" width="165" />
        <el-table-column label="作废(元)" align="center" width="90">
          <template #default="scope">{{ scope.row.voidAmount != null ? money(scope.row.voidAmount) : '-' }}</template>
        </el-table-column>
        <el-table-column label="发放" min-width="150" :show-overflow-tooltip="true">
          <template #default="scope">
            <div>{{ scope.row.source === 'auto' ? '审核通过自动发放' : '批量发放' }} · <dict-tag :options="portal_voucher_edition" :value="scope.row.edition" class="inline-tag" /></div>
            <div class="sub-text">{{ scope.row.batchNo || scope.row.refKey || '' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="发放时间" align="center" prop="createTime" width="165" />
        <el-table-column label="备注" prop="remark" min-width="150" :show-overflow-tooltip="true" />
        <el-table-column label="操作" align="center" width="80" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-button v-if="scope.row.status === '0'" v-hasPermi="['portal:voucher:edit']" link type="danger" @click="handleVoid(scope.row)">作废</el-button>
          </template>
        </el-table-column>
      </el-table>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
  </div>
</template>

<script setup name="PortalVoucher" lang="ts">
import { listVoucher, runVoucherExpire, voidVoucher } from '@/api/portal/wallet';
import type { VoucherQuery, VoucherVO } from '@/api/portal/wallet/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';
import { download } from '@/utils/request';

const { portal_voucher_type, portal_voucher_status, portal_voucher_edition } = toRefs<any>(
  useDict('portal_voucher_type', 'portal_voucher_status', 'portal_voucher_edition')
);

const route = useRoute();
const vouchers = ref<VoucherVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const running = ref(false);

const queryParams = ref<VoucherQuery>({
  pageNum: 1,
  pageSize: 20,
  phone: '',
  voucherType: '',
  status: '',
  edition: '',
  source: '',
  // 从「批量发放」点「看券」过来时带上批次号
  batchNo: (route.query.batchNo as string) || ''
});

const money = (value?: number | string) => Number(value || 0).toFixed(2);

const getList = async () => {
  await withLoading(async () => {
    const res = await listVoucher(queryParams.value);
    vouchers.value = res.data?.rows;
    total.value = res.data?.total;
  });
};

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

const handleVoid = async (row: VoucherVO) => {
  const { value } = await modal.prompt(
    row.voucherType === '1'
      ? `作废「${row.voucherName}」：先记一次用量，再从持券人余额里回收这张券还没用完的部分（不超过当前余额）。请写作废原因：`
      : `作废「${row.voucherName}」：剩余的算力券金额清零。请写作废原因：`
  );
  await voidVoucher(row.voucherId, value || '');
  modal.msgSuccess('已作废');
  await getList();
};

const runExpire = async () => {
  running.value = true;
  try {
    const { data } = await runVoucherExpire();
    modal.msgSuccess(
      `记账 ${data?.settled ?? 0} 人，到期作废 ${data?.expired ?? 0} 张，快到期提醒 ${data?.reminded ?? 0} 张${data?.failed ? `，失败 ${data.failed}（下一轮自动重试）` : ''}`
    );
    await getList();
  } finally {
    running.value = false;
  }
};

const handleExport = () => {
  download('/portal/voucher/export', { ...queryParams.value }, `券记录_${new Date().getTime()}.xlsx`);
};

onMounted(getList);
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.sub-text {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.inline-tag {
  display: inline-block;
}
</style>

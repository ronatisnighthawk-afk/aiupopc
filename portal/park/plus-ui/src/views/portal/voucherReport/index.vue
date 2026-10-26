<template>
  <div class="p-2 app-container portal-voucher-report-page">
    <div class="search-wrap">
      <el-card shadow="hover" class="search-panel">
        <template #header>
          <div class="panel-heading">
            <div>
              <span class="panel-kicker">Report Range</span>
              <h3>统计范围</h3>
            </div>
          </div>
        </template>
        <el-form :model="queryParams" :inline="true" class="query-form">
          <el-form-item label="时间段">
            <el-date-picker
              v-model="range"
              type="daterange"
              value-format="YYYY-MM-DD"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              :clearable="false"
            />
          </el-form-item>
          <el-form-item label="版本">
            <el-select v-model="queryParams.edition" placeholder="全部" clearable>
              <el-option v-for="dict in portal_voucher_edition" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="getList">统计</el-button>
            <el-button v-hasPermi="['portal:voucherReport:export']" type="success" plain icon="Download" @click="handleExport">导出</el-button>
          </el-form-item>
        </el-form>
      </el-card>
    </div>

    <el-card shadow="hover" class="table-panel">
      <template #header>
        <div class="toolbar-shell">
          <div class="table-heading">
            <span class="panel-kicker">Subsidy Report</span>
            <h3>券补报表</h3>
            <p>
              时间段内（含首尾两天）按版本、券种统计：发放 = 发出的券面值；使用 = 模型券摊到的用量 + 算力券审批抵扣；作废 = 到期或手动作废时回收的金额。
              「当前未使用」是现在还没用完、没到期的券。人数按人去重，合计行的人数不重复计算。
            </p>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="rows" :row-class-name="rowClass">
        <el-table-column label="版本" prop="editionLabel" width="100" />
        <el-table-column label="券种" prop="voucherTypeLabel" width="110" />
        <el-table-column label="发放" align="center">
          <el-table-column label="金额(元)" align="right" width="110">
            <template #default="scope">{{ money(scope.row.issueAmount) }}</template>
          </el-table-column>
          <el-table-column label="张数" align="center" prop="issueCount" width="70" />
          <el-table-column label="人数" align="center" prop="issueUsers" width="70" />
        </el-table-column>
        <el-table-column label="使用" align="center">
          <el-table-column label="金额(元)" align="right" width="110">
            <template #default="scope">{{ money(scope.row.useAmount) }}</template>
          </el-table-column>
          <el-table-column label="人数" align="center" prop="useUsers" width="70" />
        </el-table-column>
        <el-table-column label="作废" align="center">
          <el-table-column label="金额(元)" align="right" width="110">
            <template #default="scope">{{ money(scope.row.voidAmount) }}</template>
          </el-table-column>
          <el-table-column label="人数" align="center" prop="voidUsers" width="70" />
        </el-table-column>
        <el-table-column label="当前未使用" align="center">
          <el-table-column label="金额(元)" align="right" width="110">
            <template #default="scope">{{ money(scope.row.remainAmount) }}</template>
          </el-table-column>
          <el-table-column label="人数" align="center" prop="remainUsers" width="70" />
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup name="PortalVoucherReport" lang="ts">
import { listVoucherReport } from '@/api/portal/wallet';
import type { VoucherReportRow } from '@/api/portal/wallet/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useDict } from '@/utils/dict';
import { download } from '@/utils/request';

const { portal_voucher_edition } = toRefs<any>(useDict('portal_voucher_edition'));

const pad = (n: number) => String(n).padStart(2, '0');
const fmt = (d: Date) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const today = new Date();
const range = ref<[string, string]>([fmt(new Date(today.getFullYear(), today.getMonth(), 1)), fmt(today)]);
const queryParams = ref<{ edition?: string }>({ edition: '' });
const rows = ref<VoucherReportRow[]>([]);
const { loading, withLoading } = useLoading(true);

const params = () => ({ startDate: range.value[0], endDate: range.value[1], edition: queryParams.value.edition || undefined });
const money = (value?: number | string) => Number(value || 0).toFixed(2);
const rowClass = ({ row }: { row: VoucherReportRow }) => (row.edition === 'all' ? 'total-row' : '');

const getList = async () => {
  await withLoading(async () => {
    rows.value = (await listVoucherReport(params())).data || [];
  });
};

const handleExport = () => {
  download('/portal/voucherReport/export', params(), `券补报表_${range.value[0]}_${range.value[1]}.xlsx`);
};

onMounted(getList);
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

:deep(.total-row) {
  font-weight: 600;
  background: var(--el-fill-color-light);
}
</style>

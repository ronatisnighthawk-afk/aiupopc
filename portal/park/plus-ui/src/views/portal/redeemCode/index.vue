<template>
  <div class="p-2 app-container portal-redeem-code-page">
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
          <el-form-item label="兑换码" prop="code">
            <el-input v-model="queryParams.code" placeholder="可只输入一部分" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="批次名称" prop="batchName">
            <el-input v-model="queryParams.batchName" placeholder="请输入批次名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="批次号" prop="batchNo">
            <el-input v-model="queryParams.batchNo" placeholder="导出时必填，见列表批次下方" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select v-model="queryParams.status" placeholder="全部" clearable>
              <el-option v-for="dict in portal_redeem_status" :key="dict.value" :label="dict.label" :value="dict.value" />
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
            <span class="panel-kicker">Redeem Codes</span>
            <h3>兑换码</h3>
            <p>
              共 {{ total }} 个。线下收款或对公采购后生成兑换码发给客户，客户在个人中心「Token 与 API」兑换，面值按 Token
              超市的人民币汇率充进他的账号。已使用的兑换码不能删除，留作对账。
            </p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['portal:redeemCode:add']" type="primary" plain icon="Plus" @click="openGenerate">生成兑换码</el-button>
            <el-button v-hasPermi="['portal:redeemCode:export']" type="success" plain icon="Download" :loading="exporting" @click="handleExport">
              导出批次
            </el-button>
            <el-button
              v-hasPermi="['portal:redeemCode:edit']"
              type="warning"
              plain
              icon="CircleClose"
              :disabled="multiple"
              @click="handleVoid()"
            >
              作废
            </el-button>
            <el-button
              v-hasPermi="['portal:redeemCode:remove']"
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

      <el-table v-loading="loading" border class="data-table" :data="codeList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="兑换码" min-width="200">
          <template #default="scope">
            <span class="code-text">{{ scope.row.code }}</span>
            <el-button link type="primary" icon="DocumentCopy" class="copy-btn" @click="copy(scope.row.code)"></el-button>
          </template>
        </el-table-column>
        <el-table-column label="面值(元)" align="center" prop="amount" width="100" />
        <el-table-column label="批次" min-width="160" :show-overflow-tooltip="true">
          <template #default="scope">
            <div>{{ scope.row.batchName }}</div>
            <div class="sub-text">{{ scope.row.batchNo }}</div>
          </template>
        </el-table-column>
        <el-table-column label="客户备注" prop="remark" min-width="160" :show-overflow-tooltip="true">
          <template #default="scope">{{ scope.row.remark || '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" align="center" prop="status" width="90">
          <template #default="scope">
            <dict-tag :options="portal_redeem_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="兑换截止" align="center" prop="expireTime" width="170">
          <template #default="scope">{{ scope.row.expireTime || '不限' }}</template>
        </el-table-column>
        <el-table-column label="兑换账号" align="center" prop="usedByName" min-width="150" :show-overflow-tooltip="true">
          <template #default="scope">
            <template v-if="scope.row.usedSource">
              <el-tag size="small" type="info">{{ sourceLabel(scope.row.usedSource) }}</el-tag>
              {{ scope.row.usedName || '-' }}
            </template>
            <template v-else>{{ scope.row.usedByName || '-' }}</template>
          </template>
        </el-table-column>
        <el-table-column label="兑换时间" align="center" prop="usedTime" width="170">
          <template #default="scope">{{ scope.row.usedTime || '-' }}</template>
        </el-table-column>
        <el-table-column label="生成时间" align="center" prop="createTime" width="170" />
      </el-table>

      <pagination
        v-show="total > 0"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        :total="total"
        @pagination="getList"
      />
    </el-card>

    <el-dialog v-model="generateDialog.visible" title="生成兑换码" width="560px" append-to-body destroy-on-close>
      <el-form ref="generateFormRef" :model="generateForm" :rules="generateRules" label-width="96px">
        <el-form-item label="批次名称" prop="batchName">
          <el-input v-model="generateForm.batchName" maxlength="100" placeholder="如：10 月对公采购-某公司、活动体验券" />
        </el-form-item>
        <el-form-item label="面值(元)" prop="amount">
          <el-input-number v-model="generateForm.amount" :min="0.01" :max="100000" :precision="2" controls-position="right" />
        </el-form-item>
        <el-form-item label="数量" prop="count">
          <el-input-number v-model="generateForm.count" :min="1" :max="500" controls-position="right" />
          <span class="form-hint">合计 {{ totalAmount }} 元</span>
        </el-form-item>
        <el-form-item label="兑换截止">
          <el-date-picker
            v-model="generateForm.expireTime"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="不填则不限"
            :disabled-date="(date: Date) => date.getTime() < Date.now() - 86400000"
          />
        </el-form-item>
        <el-form-item label="客户备注" prop="remark">
          <el-input
            v-model="generateForm.remark"
            type="textarea"
            :rows="2"
            maxlength="500"
            placeholder="交付给企业客户时可见，如合同号、客户名。同一批码写入同一备注"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="generating" @click="submitGenerate">生 成</el-button>
          <el-button @click="closeGenerate">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <el-dialog v-model="resultDialog.visible" title="兑换码已生成" width="560px" append-to-body>
      <p class="result-tip">共 {{ generatedCodes.length }} 个，每个面值 {{ lastAmount }} 元。复制后发给客户；之后也能在列表里查到。</p>
      <el-input :model-value="generatedCodes.join('\n')" type="textarea" :rows="10" readonly class="result-codes" />
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" icon="DocumentCopy" @click="copy(generatedCodes.join('\n'))">全部复制</el-button>
          <el-button @click="resultDialog.visible = false">关 闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="PortalRedeemCode" lang="ts">
import { delPortalRedeemCode, exportPortalRedeemCode, generatePortalRedeemCode, listPortalRedeemCode, voidPortalRedeemCode } from '@/api/portal/redeemCode';
import type { PortalRedeemCodeGenerateForm, PortalRedeemCodeQuery, PortalRedeemCodeVO } from '@/api/portal/redeemCode/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useDialogState } from '@/hooks/dialog/useDialogState';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';
import { blobValidate } from '@/utils/ruoyi';
import { saveBlob } from '@/utils/save';

const { portal_redeem_status } = toRefs<any>(useDict('portal_redeem_status'));

/** 在其他版本门户兑换的用户（兑换码统一在公共 AI 平台核销） */
const SOURCE_LABELS: Record<string, string> = { park: '园区版', edu: '校园版' };
const sourceLabel = (source: string) => SOURCE_LABELS[source] || source;

const codeList = ref<PortalRedeemCodeVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const generateFormRef = ref<ElFormInstance>();
const generating = ref(false);
const exporting = ref(false);
const generatedCodes = ref<string[]>([]);
const lastAmount = ref(0);

const queryParams = ref<PortalRedeemCodeQuery>({
  pageNum: 1,
  pageSize: 20,
  code: '',
  batchNo: '',
  batchName: '',
  status: ''
});

const emptyForm = (): PortalRedeemCodeGenerateForm => ({ count: 1, amount: 100, batchName: '', expireTime: undefined, remark: '' });
const generateForm = ref<PortalRedeemCodeGenerateForm>(emptyForm());
const generateRules = {
  batchName: [{ required: true, message: '请填写批次名称', trigger: 'blur' }],
  amount: [{ required: true, message: '请填写面值', trigger: 'blur' }],
  count: [{ required: true, message: '请填写数量', trigger: 'blur' }]
};
const totalAmount = computed(() => ((generateForm.value.amount || 0) * (generateForm.value.count || 0)).toFixed(2));

const { ids, multiple, handleSelectionChange } = useTableSelection<PortalRedeemCodeVO>(item => item.codeId);
const { dialog: generateDialog, openDialog: openGenerateDialog, closeDialog: closeGenerate } = useDialogState('生成兑换码');
const { dialog: resultDialog, openDialog: openResultDialog } = useDialogState('兑换码已生成');

/** 查询兑换码列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listPortalRedeemCode(queryParams.value);
    codeList.value = res.data?.rows;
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

const copy = async (text: string) => {
  try {
    await navigator.clipboard.writeText(text);
    modal.msgSuccess('已复制');
  } catch {
    modal.alert('浏览器不允许自动复制，请手动选中复制');
  }
};

/** 打开生成 */
const openGenerate = () => {
  generateForm.value = emptyForm();
  openGenerateDialog();
};

/** 提交生成 */
const submitGenerate = () => {
  generateFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      return;
    }
    await modal.confirm(`确认生成 ${generateForm.value.count} 个面值 ${generateForm.value.amount} 元的兑换码（合计 ${totalAmount.value} 元）？`);
    generating.value = true;
    try {
      const { data } = await generatePortalRedeemCode(generateForm.value);
      generatedCodes.value = data || [];
      lastAmount.value = generateForm.value.amount;
      closeGenerate();
      openResultDialog();
      await getList();
    } finally {
      generating.value = false;
    }
  });
};

/** 按筛选里的批次号导出该批全部状态 */
const handleExport = async () => {
  const batchNo = (queryParams.value.batchNo || '').trim();
  if (!/^[0-9A-Za-z]{1,32}$/.test(batchNo)) {
    modal.msgWarning('请先填写批次号（列表里批次名称下方的编号），再导出该批次');
    return;
  }
  exporting.value = true;
  try {
    const data = await exportPortalRedeemCode(batchNo);
    if (!blobValidate(data)) {
      let message = '导出失败';
      try {
        const rsp = JSON.parse(await data.text());
        message = rsp?.msg || message;
      } catch {
        // 错误体不是 JSON 时用上面的默认提示
      }
      modal.msgError(message);
      return;
    }
    saveBlob(data, `redeem-${batchNo}.csv`);
  } catch {
    // 请求拦截器已提示网络或权限错误
  } finally {
    exporting.value = false;
  }
};

/** 作废 */
const handleVoid = async () => {
  await modal.confirm('作废后这些兑换码不能再兑换（已使用的不受影响），确认作废？');
  const res: any = await voidPortalRedeemCode(ids.value);
  modal.msgSuccess(res?.msg || '已作废');
  await getList();
};

/** 删除 */
const handleDelete = async () => {
  await modal.confirm('删除选中的未使用或已作废兑换码？已使用的会保留。');
  const res: any = await delPortalRedeemCode(ids.value);
  modal.msgSuccess(res?.msg || '已删除');
  await getList();
};

onMounted(() => {
  getList();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.code-text {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  letter-spacing: 0.5px;
}

.copy-btn {
  margin-left: 6px;
}

.sub-text {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.form-hint {
  margin-left: 12px;
  color: var(--el-text-color-secondary);
}

.result-tip {
  margin: 0 0 12px;
  color: var(--el-text-color-regular);
}

.result-codes :deep(textarea) {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
}
</style>

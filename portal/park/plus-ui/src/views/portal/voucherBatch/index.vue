<template>
  <div class="p-2 app-container portal-voucher-batch-page">
    <el-card shadow="hover" class="table-panel">
      <template #header>
        <div class="toolbar-shell">
          <div class="table-heading">
            <span class="panel-kicker">Batch Issue</span>
            <h3>批量发放</h3>
            <p>
              按版本（进入过园区版 / 校园版的用户，或 AI 平台全部用户；可只发已入驻、已认证的）或手机号名单批量发券。先预览人数和总金额，确认后在后台逐个发放，
              下面的记录里看进度。同一批次对同一个人只发一次。
            </p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['portal:voucherBatch:add']" type="primary" plain icon="Plus" @click="openIssue">批量发券</el-button>
            <right-toolbar :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="batches">
        <el-table-column label="批次号" prop="batchNo" width="170" />
        <el-table-column label="券" min-width="170" :show-overflow-tooltip="true">
          <template #default="scope">
            <dict-tag :options="portal_voucher_type" :value="scope.row.voucherType" class="inline-tag" />
            {{ scope.row.voucherName }} · {{ scope.row.amount }} 元 · {{ scope.row.validDays }} 天
          </template>
        </el-table-column>
        <el-table-column label="发放对象" min-width="160" :show-overflow-tooltip="true">
          <template #default="scope">{{ targetLabel(scope.row) }}</template>
        </el-table-column>
        <el-table-column label="记入版本" align="center" width="90">
          <template #default="scope">
            <dict-tag :options="portal_voucher_edition" :value="scope.row.edition" />
          </template>
        </el-table-column>
        <el-table-column label="进度" align="center" width="150">
          <template #default="scope">
            {{ scope.row.issuedCount }} / {{ scope.row.userCount }}
            <span v-if="scope.row.failedCount" class="fail-text">（失败 {{ scope.row.failedCount }}）</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" width="100">
          <template #default="scope">
            <dict-tag :options="portal_voucher_batch_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="说明" prop="remark" min-width="140" :show-overflow-tooltip="true" />
        <el-table-column label="操作人" align="center" prop="createByName" width="100" />
        <el-table-column label="时间" align="center" prop="createTime" width="165" />
        <el-table-column label="操作" align="center" width="90">
          <template #default="scope">
            <el-button link type="primary" @click="viewVouchers(scope.row)">看券</el-button>
            <el-tooltip v-if="scope.row.failNote" :content="scope.row.failNote" placement="top">
              <el-button link type="danger">原因</el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="issueDialog.visible" title="批量发券" width="640px" append-to-body destroy-on-close>
      <template v-if="!preview">
        <el-form ref="formRef" :model="form" :rules="formRules" label-width="96px">
          <el-form-item label="券种" prop="ruleId">
            <el-select v-model="form.ruleId" placeholder="选择要发的券" class="full">
              <el-option
                v-for="rule in ruleOptions"
                :key="rule.ruleId"
                :label="`${rule.ruleName}（${typeLabel(rule.voucherType)} ${rule.amount} 元 · ${rule.validDays} 天）`"
                :value="rule.ruleId"
                :disabled="Number(rule.amount) <= 0"
              />
            </el-select>
            <div class="form-hint">面值为 0 的券种不能发，先到「券种与规则」里填写面值</div>
          </el-form-item>
          <el-form-item label="发放对象" prop="targetType">
            <el-radio-group v-model="form.targetType">
              <el-radio value="edition">按版本</el-radio>
              <el-radio value="phones">按手机号名单</el-radio>
            </el-radio-group>
          </el-form-item>
          <template v-if="form.targetType === 'edition'">
            <el-form-item label="版本" prop="targetEdition">
              <el-radio-group v-model="form.targetEdition">
                <el-radio value="park">园区版用户</el-radio>
                <el-radio value="edu">校园版用户</el-radio>
                <el-radio value="ai">AI 平台全部用户</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item v-if="form.targetEdition !== 'ai'">
              <el-checkbox v-model="form.verifiedOnly">{{ form.targetEdition === 'edu' ? '只发已通过学生认证的' : '只发已入驻的' }}</el-checkbox>
            </el-form-item>
          </template>
          <template v-else>
            <el-form-item label="手机号" prop="phones">
              <el-input v-model="form.phones" type="textarea" :rows="6" placeholder="一行一个，也可以用逗号、空格分隔；只会发给已注册 AI 平台的手机号" />
            </el-form-item>
            <el-form-item label="记入版本" prop="edition">
              <el-select v-model="form.edition">
                <el-option v-for="dict in portal_voucher_edition" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
              <div class="form-hint">券补报表按它统计（是哪个园区、学校的补贴）</div>
            </el-form-item>
          </template>
          <el-form-item label="发放说明" prop="remark">
            <el-input v-model="form.remark" maxlength="200" placeholder="如：10 月园区补贴、某次活动，写进每张券的备注" />
          </el-form-item>
        </el-form>
      </template>

      <template v-else>
        <el-alert type="info" :closable="false" show-icon class="preview-alert">
          将给 <b>{{ preview.count }}</b> 人各发一张「{{ preview.voucherName }}」（{{ typeLabel(preview.voucherType) }} {{ preview.amount }} 元），
          合计 <b>{{ preview.totalAmount }}</b> 元，{{ preview.expireDate }} 到期，记入「{{ editionLabel(preview.edition) }}」。
        </el-alert>
        <p v-if="preview.unmatchedCount" class="warn-text">
          {{ preview.unmatchedCount }} 个手机号还没有注册 AI 平台账号，不会发：{{ preview.unmatched.join('、') }}{{ preview.unmatchedCount > preview.unmatched.length ? ' 等' : '' }}
        </p>
        <p v-if="preview.invalid.length" class="warn-text">格式不对、已跳过：{{ preview.invalid.join('、') }}</p>
        <el-table :data="preview.sample" size="small" border max-height="260">
          <el-table-column label="用户ID" prop="userId" width="170" />
          <el-table-column label="昵称" prop="nickName" min-width="100" :show-overflow-tooltip="true" />
          <el-table-column label="手机号" prop="phone" width="120" />
          <el-table-column label="进入过的门户" min-width="110">
            <template #default="scope">{{ sitesLabel(scope.row.sites) }}</template>
          </el-table-column>
        </el-table>
        <p v-if="preview.count > preview.sample.length" class="sub-text">只列出前 {{ preview.sample.length }} 人。预览 15 分钟内有效。</p>
      </template>

      <template #footer>
        <div class="dialog-footer">
          <template v-if="!preview">
            <el-button type="primary" :loading="working" @click="doPreview">预 览</el-button>
            <el-button @click="closeIssueDialog">取 消</el-button>
          </template>
          <template v-else>
            <el-button type="primary" :loading="working" @click="doConfirm">确认发放</el-button>
            <el-button @click="preview = null">返回修改</el-button>
          </template>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="PortalVoucherBatch" lang="ts">
import { confirmVoucherBatch, listVoucherBatch, previewVoucherBatch, voucherRuleOptions } from '@/api/portal/wallet';
import type { VoucherBatchForm, VoucherBatchPreview, VoucherBatchVO, VoucherRuleVO } from '@/api/portal/wallet/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useDialogState } from '@/hooks/dialog/useDialogState';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';

const { portal_voucher_type, portal_voucher_edition, portal_voucher_batch_status } = toRefs<any>(
  useDict('portal_voucher_type', 'portal_voucher_edition', 'portal_voucher_batch_status')
);

const router = useRouter();
const batches = ref<VoucherBatchVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const queryParams = ref<PageQuery>({ pageNum: 1, pageSize: 20 });
const ruleOptions = ref<VoucherRuleVO[]>([]);
const formRef = ref<ElFormInstance>();
const working = ref(false);
const preview = ref<VoucherBatchPreview | null>(null);
let timer: ReturnType<typeof setInterval> | undefined;

const emptyForm = (): VoucherBatchForm => ({
  ruleId: undefined,
  targetType: 'edition',
  targetEdition: 'park',
  verifiedOnly: true,
  phones: '',
  edition: 'ai',
  remark: ''
});
const form = ref<VoucherBatchForm>(emptyForm());
const formRules = {
  ruleId: [{ required: true, message: '请选择券种', trigger: 'change' }],
  targetType: [{ required: true, message: '请选择发放对象', trigger: 'change' }]
};

const { dialog: issueDialog, openDialog: openIssueDialog, closeDialog: closeIssueDialog } = useDialogState('批量发券');

const SITES: Record<string, string> = { park: '园区版', edu: '校园版' };
const typeLabel = (type: string) => (type === '2' ? '算力券' : '模型券');
const editionLabel = (value: string) => (portal_voucher_edition.value || []).find((d: any) => d.value === value)?.label || value;
const sitesLabel = (sites?: string) => (sites ? sites.split(',').map(s => SITES[s] || s).join('、') : '-');
const targetLabel = (row: VoucherBatchVO) => {
  if (row.targetType === 'phones') {
    const n = (row.targetValue || '').split('\n').filter(Boolean).length;
    return `手机号名单（${n} 个）`;
  }
  const [edition, flag] = (row.targetValue || '').split(':');
  const name = { park: '园区版用户', edu: '校园版用户', ai: 'AI 平台全部用户' }[edition] || edition;
  return flag === 'verified' ? `${name}（${edition === 'edu' ? '已认证' : '已入驻'}）` : name;
};

const getList = async () => {
  await withLoading(async () => {
    const res = await listVoucherBatch(queryParams.value);
    batches.value = res.data?.rows;
    total.value = res.data?.total;
  });
  // 有正在发放的批次时自动刷新进度
  const running = batches.value.some(b => b.status === '0');
  if (running && !timer) {
    timer = setInterval(getList, 3000);
  } else if (!running && timer) {
    clearInterval(timer);
    timer = undefined;
  }
};

const openIssue = async () => {
  form.value = emptyForm();
  preview.value = null;
  ruleOptions.value = (await voucherRuleOptions()).data || [];
  openIssueDialog();
};

const doPreview = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      return;
    }
    working.value = true;
    try {
      preview.value = (await previewVoucherBatch(form.value)).data;
    } finally {
      working.value = false;
    }
  });
};

const doConfirm = async () => {
  if (!preview.value) {
    return;
  }
  await modal.confirm(`确认给 ${preview.value.count} 人发券，合计 ${preview.value.totalAmount} 元？发出后到账，不能撤回（可以在「券记录」里逐张作废）。`);
  working.value = true;
  try {
    const res: any = await confirmVoucherBatch(preview.value.token);
    modal.msgSuccess(`已开始发放，批次 ${res.data}`);
    closeIssueDialog();
    preview.value = null;
    await getList();
  } finally {
    working.value = false;
  }
};

const viewVouchers = (row: VoucherBatchVO) => {
  router.push({ path: '/wallet/voucher', query: { batchNo: row.batchNo } });
};

onMounted(getList);
onBeforeUnmount(() => {
  if (timer) {
    clearInterval(timer);
  }
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.full {
  width: 100%;
}

.form-hint,
.sub-text {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.preview-alert {
  margin-bottom: 12px;
}

.warn-text {
  margin: 0 0 10px;
  font-size: 13px;
  color: var(--el-color-warning);
  word-break: break-all;
}

.fail-text {
  color: var(--el-color-danger);
}

.inline-tag {
  display: inline-block;
  margin-right: 4px;
}
</style>

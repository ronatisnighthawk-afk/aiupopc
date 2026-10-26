<template>
  <div class="p-2 app-container portal-voucher-rule-page">
    <el-card shadow="hover" class="table-panel">
      <template #header>
        <div class="toolbar-shell">
          <div class="table-heading">
            <span class="panel-kicker">Voucher Rules</span>
            <h3>券种与规则</h3>
            <p>
              券种决定券名称、面值、有效期和用途。模型券到账后充进用户的 Token 余额，先扣券、后扣余额，到期没用完的作废；算力券不进余额，
              在「算力申请」审核通过时选择抵扣。自动发放默认全部关闭，补贴标准谈定后填好面值再开启，开启后只给之后审核通过的发。
            </p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['portal:voucherRule:add']" type="primary" plain icon="Plus" @click="openAdd">新增券种</el-button>
            <right-toolbar :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="rules">
        <el-table-column label="券名称" prop="ruleName" min-width="150" :show-overflow-tooltip="true" />
        <el-table-column label="券种" align="center" width="90">
          <template #default="scope">
            <dict-tag :options="portal_voucher_type" :value="scope.row.voucherType" />
          </template>
        </el-table-column>
        <el-table-column label="面值(元)" align="center" prop="amount" width="100" />
        <el-table-column label="有效期" align="center" width="90">
          <template #default="scope">{{ scope.row.validDays }} 天</template>
        </el-table-column>
        <el-table-column label="发放时机" align="center" min-width="150">
          <template #default="scope">
            <dict-tag :options="portal_voucher_trigger" :value="scope.row.triggerEvent" />
          </template>
        </el-table-column>
        <el-table-column label="自动发放" align="center" width="110">
          <template #default="scope">
            <template v-if="scope.row.triggerEvent === 'none'">-</template>
            <el-switch
              v-else
              :model-value="scope.row.status === '0'"
              :disabled="!canEdit"
              :loading="switching === scope.row.ruleId"
              @change="(on: string | number | boolean) => toggle(scope.row, Boolean(on))"
            />
          </template>
        </el-table-column>
        <el-table-column label="开启时间" align="center" width="165">
          <template #default="scope">{{ scope.row.status === '0' ? scope.row.enableTime || '-' : '-' }}</template>
        </el-table-column>
        <el-table-column label="已发出" align="center" width="80" prop="issuedCount" />
        <el-table-column label="用途说明" prop="scopeNote" min-width="180" :show-overflow-tooltip="true" />
        <el-table-column label="操作" align="center" width="110" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="修改" placement="top">
              <el-button v-hasPermi="['portal:voucherRule:edit']" link type="primary" icon="Edit" @click="openEdit(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button v-hasPermi="['portal:voucherRule:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="formDialog.visible" :title="form.ruleId ? '修改券种' : '新增券种'" width="600px" append-to-body destroy-on-close>
      <el-alert v-if="form.ruleId && editingOn" type="warning" :closable="false" show-icon class="form-alert">
        这个券种正在自动发放：改面值、有效期只影响之后发出的券，已发出的不变。
      </el-alert>
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="96px">
        <el-form-item label="券名称" prop="ruleName">
          <el-input v-model="form.ruleName" maxlength="60" placeholder="用户在钱包里看到的名字，如「入驻模型券」" />
        </el-form-item>
        <el-form-item label="券种" prop="voucherType">
          <el-radio-group v-model="form.voucherType">
            <el-radio value="1">模型券（充进 Token 余额）</el-radio>
            <el-radio value="2">算力券（审批算力申请时抵扣）</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="面值(元)" prop="amount">
          <el-input-number v-model="form.amount" :min="0" :max="100000" :precision="2" controls-position="right" />
          <span class="form-hint">每人每次发一张；为 0 时不能开启自动发放</span>
        </el-form-item>
        <el-form-item label="有效期" prop="validDays">
          <el-input-number v-model="form.validDays" :min="1" :max="3650" controls-position="right" />
          <span class="form-hint">天，从发放时算</span>
        </el-form-item>
        <el-form-item label="发放时机" prop="triggerEvent">
          <el-select v-model="form.triggerEvent">
            <el-option v-for="dict in portal_voucher_trigger" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="用途说明" prop="scopeNote">
          <el-input v-model="form.scopeNote" maxlength="200" placeholder="用户在钱包里看到，如「模型 API 调用与 AIGC 创作通用」" />
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="form.sort" :min="0" :max="999" controls-position="right" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="500" placeholder="如：补贴依据、谈定时间，仅后台可见" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="saving" @click="submitForm">保 存</el-button>
          <el-button @click="closeFormDialog">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="PortalVoucherRule" lang="ts">
import { addVoucherRule, changeVoucherRuleStatus, delVoucherRule, listVoucherRule, updateVoucherRule } from '@/api/portal/wallet';
import type { VoucherRuleForm, VoucherRuleVO } from '@/api/portal/wallet/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useDialogState } from '@/hooks/dialog/useDialogState';
import modal from '@/plugins/modal';
import { checkPermi } from '@/utils/permission';
import { useDict } from '@/utils/dict';

const { portal_voucher_type, portal_voucher_trigger } = toRefs<any>(useDict('portal_voucher_type', 'portal_voucher_trigger'));

const rules = ref<VoucherRuleVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const queryParams = ref<PageQuery>({ pageNum: 1, pageSize: 20 });
const formRef = ref<ElFormInstance>();
const saving = ref(false);
const switching = ref<string | number | null>(null);
const editingOn = ref(false);
const canEdit = computed(() => checkPermi(['portal:voucherRule:edit']));

const emptyForm = (): VoucherRuleForm => ({
  ruleId: undefined,
  ruleName: '',
  voucherType: '1',
  amount: 0,
  validDays: 30,
  scopeNote: '',
  triggerEvent: 'none',
  sort: 0,
  remark: ''
});
const form = ref<VoucherRuleForm>(emptyForm());
const formRules = {
  ruleName: [{ required: true, message: '请填写券名称', trigger: 'blur' }],
  voucherType: [{ required: true, message: '请选择券种', trigger: 'change' }],
  amount: [{ required: true, message: '请填写面值', trigger: 'blur' }],
  validDays: [{ required: true, message: '请填写有效期', trigger: 'blur' }],
  triggerEvent: [{ required: true, message: '请选择发放时机', trigger: 'change' }]
};

const { dialog: formDialog, openDialog: openFormDialog, closeDialog: closeFormDialog } = useDialogState('券种');

const getList = async () => {
  await withLoading(async () => {
    const res = await listVoucherRule(queryParams.value);
    rules.value = res.data?.rows;
    total.value = res.data?.total;
  });
};

const openAdd = () => {
  form.value = emptyForm();
  editingOn.value = false;
  openFormDialog();
};

const openEdit = (row: VoucherRuleVO) => {
  form.value = {
    ruleId: row.ruleId,
    ruleName: row.ruleName,
    voucherType: row.voucherType,
    amount: Number(row.amount),
    validDays: row.validDays,
    scopeNote: row.scopeNote || '',
    triggerEvent: row.triggerEvent,
    sort: row.sort ?? 0,
    remark: row.remark || ''
  };
  editingOn.value = row.status === '0';
  openFormDialog();
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      return;
    }
    saving.value = true;
    try {
      await (form.value.ruleId ? updateVoucherRule(form.value) : addVoucherRule(form.value));
      modal.msgSuccess('已保存');
      closeFormDialog();
      await getList();
    } finally {
      saving.value = false;
    }
  });
};

/** 开启 / 关闭自动发放 */
const toggle = async (row: VoucherRuleVO, on: boolean) => {
  if (on) {
    await modal.confirm(
      `开启后，「${dictLabel(row.triggerEvent)}」时给对方自动发一张「${row.ruleName}」（${row.amount} 元，${row.validDays} 天有效）。只给开启之后审核通过的发，确认开启？`
    );
  } else {
    await modal.confirm(`关闭后不再自动发「${row.ruleName}」，已发出的券不受影响。确认关闭？`);
  }
  switching.value = row.ruleId;
  try {
    await changeVoucherRuleStatus(row.ruleId, on ? '0' : '1');
    modal.msgSuccess(on ? '已开启自动发放' : '已关闭自动发放');
    await getList();
  } finally {
    switching.value = null;
  }
};

const dictLabel = (value: string) => (portal_voucher_trigger.value || []).find((d: any) => d.value === value)?.label || value;

const handleDelete = async (row: VoucherRuleVO) => {
  await modal.confirm(`删除券种「${row.ruleName}」？已经发过券的券种不能删除，可以关闭自动发放。`);
  await delVoucherRule(row.ruleId);
  modal.msgSuccess('已删除');
  await getList();
};

onMounted(getList);
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.form-hint {
  margin-left: 12px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.form-alert {
  margin-bottom: 16px;
}
</style>

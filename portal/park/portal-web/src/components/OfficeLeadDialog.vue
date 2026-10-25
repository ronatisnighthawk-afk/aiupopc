<template>
  <el-dialog
    :model-value="modelValue"
    :title="form.leadType === '1' ? '申请试用' : '采购咨询'"
    width="560px"
    append-to-body
    destroy-on-close
    @update:model-value="(value: boolean) => emit('update:modelValue', value)"
    @open="prefill"
  >
    <div v-if="product" class="lead-target">
      <div class="lead-name">{{ product.name }}</div>
      <div class="muted">{{ product.vendor }}<template v-if="product.slogan"> · {{ product.slogan }}</template></div>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
      <el-form-item label="咨询类型" prop="leadType">
        <el-radio-group v-model="form.leadType">
          <el-radio value="1" :disabled="product?.trialEnabled !== 'Y'">申请试用</el-radio>
          <el-radio value="2">采购咨询</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item :label="site.office.orgLabel" prop="companyName">
        <el-input v-model="form.companyName" maxlength="100" :placeholder="site.office.orgPlaceholder" />
      </el-form-item>
      <el-form-item label="联系人" prop="contactName">
        <el-input v-model="form.contactName" maxlength="50" placeholder="请输入联系人姓名" />
      </el-form-item>
      <el-form-item label="联系电话" prop="contactPhone">
        <el-input v-model="form.contactPhone" maxlength="20" placeholder="手机号或座机" />
      </el-form-item>
      <el-form-item label="使用人数" prop="seats">
        <el-input-number v-model="form.seats" :min="1" :max="100000" />
        <span class="unit">人（预计）</span>
      </el-form-item>
      <el-form-item label="需求说明" prop="message">
        <el-input
          v-model="form.message"
          type="textarea"
          :rows="3"
          maxlength="500"
          show-word-limit
          placeholder="例如：主要用来写方案和做表格，希望先给 5 个人试用"
        />
      </el-form-item>
      <el-form-item prop="agree" class="agree-item">
        <el-checkbox v-model="form.agree">
          我同意平台就本次咨询与我联系，开通需要时将单位名称、联系人和电话提供给对应厂商或其授权服务商
        </el-checkbox>
        <router-link to="/privacy" target="_blank" class="privacy-link">《隐私政策》</router-link>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">提交</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import { reactive, ref } from 'vue';
import { type OfficeProduct, submitOfficeLead } from '@/api/office';
import { site } from '@/config/site';
import { userState } from '@/store/user';
import { currentRef } from '@/utils/promo';

const props = defineProps<{ modelValue: boolean; product: OfficeProduct | null; leadType: string }>();
const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void;
  (e: 'submitted'): void;
}>();

const formRef = ref<FormInstance>();
const submitting = ref(false);
const form = reactive({
  leadType: '1',
  companyName: '',
  contactName: '',
  contactPhone: '',
  seats: 5 as number | undefined,
  message: '',
  agree: false
});

const rules: FormRules = {
  leadType: [{ required: true, message: '请选择咨询类型', trigger: 'change' }],
  companyName: [{ required: true, message: `请输入${site.office.orgLabel}`, trigger: 'blur' }],
  contactName: [{ required: true, message: '请输入联系人', trigger: 'blur' }],
  contactPhone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^[0-9+\-\s]{6,20}$/, message: '联系电话格式不正确', trigger: 'blur' }
  ],
  agree: [
    {
      validator: (_rule, value, callback) => (value ? callback() : callback(new Error('请先勾选同意'))),
      trigger: 'change'
    }
  ]
};

/** 打开时按入口设定类型，联系人和电话先用账号信息填上 */
const prefill = () => {
  form.leadType = props.product?.trialEnabled === 'Y' ? props.leadType : '2';
  form.contactName = form.contactName || userState.nickName;
  form.contactPhone = form.contactPhone || userState.phoneNumber;
  form.agree = false;
};

const submit = async () => {
  if (!props.product || !formRef.value) {
    return;
  }
  const valid = await formRef.value.validate().catch(() => false);
  if (!valid) {
    return;
  }
  submitting.value = true;
  try {
    const res = await submitOfficeLead({
      productId: props.product.productId,
      leadType: form.leadType,
      companyName: form.companyName,
      contactName: form.contactName,
      contactPhone: form.contactPhone,
      seats: form.seats,
      message: form.message,
      refCode: currentRef()
    });
    ElMessage.success(res.msg || '提交成功，我们会尽快与你联系');
    emit('update:modelValue', false);
    emit('submitted');
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    submitting.value = false;
  }
};
</script>

<style scoped>
.lead-target {
  margin-bottom: 20px;
  padding: 14px 16px;
  border-radius: 10px;
  background: var(--surface-subtle);
  border: 1px solid var(--portal-border);
}

.lead-name {
  font-weight: 600;
  margin-bottom: 4px;
}

.unit {
  margin-left: 8px;
  color: var(--portal-text-2);
}

.agree-item :deep(.el-form-item__content) {
  line-height: 1.6;
}

.agree-item :deep(.el-checkbox) {
  height: auto;
  white-space: normal;
  align-items: flex-start;
}

.agree-item :deep(.el-checkbox__label) {
  white-space: normal;
  font-size: 13px;
  color: var(--portal-text-2);
}

.privacy-link {
  font-size: 13px;
  color: var(--primary);
}
</style>

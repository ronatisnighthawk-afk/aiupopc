<template>
  <el-dialog
    :model-value="modelValue"
    title="算力资源申请"
    width="560px"
    append-to-body
    destroy-on-close
    @update:model-value="(value: boolean) => emit('update:modelValue', value)"
  >
    <div v-if="compute" class="apply-target">
      <div class="apply-name">{{ compute.name }}</div>
      <div class="muted">
        {{ compute.gpuModel }}{{ compute.gpuCount ? ' × ' + compute.gpuCount : '' }}
        <template v-if="compute.deployType"> · {{ labelOf(deployTypes, compute.deployType) }}</template>
      </div>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
      <el-form-item label="企业名称" prop="companyName">
        <el-input v-model="form.companyName" maxlength="100" placeholder="请输入企业全称" />
      </el-form-item>
      <el-form-item label="联系人" prop="contactName">
        <el-input v-model="form.contactName" maxlength="50" placeholder="请输入联系人姓名" />
      </el-form-item>
      <el-form-item label="联系电话" prop="contactPhone">
        <el-input v-model="form.contactPhone" maxlength="20" placeholder="手机号或座机" />
      </el-form-item>
      <el-form-item label="申请数量" prop="quantity">
        <el-input-number v-model="form.quantity" :min="1" :max="999" />
        <span class="unit">台</span>
      </el-form-item>
      <el-form-item label="租用时长" prop="durationMonths">
        <el-input-number v-model="form.durationMonths" :min="1" :max="60" />
        <span class="unit">个月</span>
      </el-form-item>
      <el-form-item label="用途说明" prop="purpose">
        <el-input
          v-model="form.purpose"
          type="textarea"
          :rows="3"
          maxlength="500"
          show-word-limit
          placeholder="例如：大模型微调、推理服务部署"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">提交申请</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import { reactive, ref } from 'vue';
import { type ComputeItem, submitComputeApply } from '@/api/portal';
import { deployTypes, labelOf } from '@/constants/dicts';

const props = defineProps<{ modelValue: boolean; compute: ComputeItem | null }>();
const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void;
  (e: 'submitted'): void;
}>();

const formRef = ref<FormInstance>();
const submitting = ref(false);
const form = reactive({
  companyName: '',
  contactName: '',
  contactPhone: '',
  quantity: 1,
  durationMonths: 1,
  purpose: ''
});

const rules: FormRules = {
  companyName: [{ required: true, message: '请输入企业名称', trigger: 'blur' }],
  contactName: [{ required: true, message: '请输入联系人', trigger: 'blur' }],
  contactPhone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^[0-9+\-\s]{6,20}$/, message: '联系电话格式不正确', trigger: 'blur' }
  ]
};

const submit = async () => {
  if (!props.compute || !formRef.value) {
    return;
  }
  const valid = await formRef.value.validate().catch(() => false);
  if (!valid) {
    return;
  }
  submitting.value = true;
  try {
    const res = await submitComputeApply({ computeId: props.compute.computeId, ...form });
    ElMessage.success(res.msg || '申请已提交，请等待审核');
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
.apply-target {
  margin-bottom: 20px;
  padding: 14px 16px;
  border-radius: 10px;
  background: var(--surface-subtle);
  border: 1px solid var(--portal-border);
}

.apply-name {
  font-weight: 600;
  margin-bottom: 4px;
}

.unit {
  margin-left: 8px;
  color: var(--portal-text-2);
}
</style>

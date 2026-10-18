<template>
  <el-dialog
    :model-value="modelValue"
    :title="title"
    width="560px"
    append-to-body
    destroy-on-close
    @open="reset"
    @update:model-value="(value: boolean) => emit('update:modelValue', value)"
  >
    <p v-if="tip" class="form-tip">{{ tip }}</p>
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <el-form-item :label="orgLabel" prop="orgName">
        <el-input v-model="form.orgName" maxlength="100" placeholder="企业或机构名称；个人可填写姓名" />
      </el-form-item>
      <el-row :gutter="12">
        <el-col :sm="12" :xs="24">
          <el-form-item label="联系人" prop="contactName">
            <el-input v-model="form.contactName" maxlength="50" />
          </el-form-item>
        </el-col>
        <el-col :sm="12" :xs="24">
          <el-form-item label="联系电话" prop="contactPhone">
            <el-input v-model="form.contactPhone" maxlength="20" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="电子邮箱" prop="email">
        <el-input v-model="form.email" maxlength="100" placeholder="选填" />
      </el-form-item>
      <el-form-item :label="contentLabel" prop="content">
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="5"
          maxlength="2000"
          show-word-limit
          :placeholder="placeholder || '请简要说明你的需求，运营人员会尽快联系你'"
        />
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
import { submitCooperationApply } from '@/api/portal';
import { userState } from '@/store/user';

/** 服务申请、政策申报辅导、活动报名等共用的申请弹窗，提交后在后台「合作申请」里按类型处理 */
const props = withDefaults(
  defineProps<{
    modelValue: boolean;
    coopType: string;
    title: string;
    tip?: string;
    presetContent?: string;
    placeholder?: string;
    orgLabel?: string;
    contentLabel?: string;
  }>(),
  { tip: '', presetContent: '', placeholder: '', orgLabel: '单位 / 主体名称', contentLabel: '需求说明' }
);
const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void;
  (e: 'submitted'): void;
}>();

const formRef = ref<FormInstance>();
const submitting = ref(false);
const form = reactive({ orgName: '', contactName: '', contactPhone: '', email: '', content: '' });

const rules: FormRules = {
  orgName: [{ required: true, message: '请填写单位或主体名称', trigger: 'blur' }],
  contactName: [{ required: true, message: '请填写联系人', trigger: 'blur' }],
  contactPhone: [
    { required: true, message: '请填写联系电话', trigger: 'blur' },
    { pattern: /^[0-9+\-\s]{6,20}$/, message: '联系电话格式不正确', trigger: 'blur' }
  ],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  content: [{ required: true, message: '请填写需求说明', trigger: 'blur' }]
};

const reset = () => {
  form.content = props.presetContent;
  if (!form.contactName) {
    form.contactName = userState.nickName || '';
  }
};

const submit = async () => {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  submitting.value = true;
  try {
    await submitCooperationApply({ coopType: props.coopType, ...form });
    ElMessage.success('已提交，运营人员会尽快与你联系，进度可在个人中心查看');
    emit('update:modelValue', false);
    emit('submitted');
  } finally {
    submitting.value = false;
  }
};
</script>

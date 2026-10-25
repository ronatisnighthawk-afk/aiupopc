<template>
  <el-dialog
    :model-value="modelValue"
    :title="userState.phoneNumber ? '更换手机号' : '绑定手机号'"
    width="440px"
    append-to-body
    destroy-on-close
    @update:model-value="emit('update:modelValue', $event)"
  >
    <p class="bind-tip">绑定后可以用手机号登录、找回密码，审核结果也会通知到这个号码。</p>
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @keyup.enter="submit">
      <el-form-item prop="phone" label="手机号">
        <el-input v-model="form.phone" placeholder="11 位手机号" maxlength="11" inputmode="numeric" autocomplete="tel" />
      </el-form-item>
      <SmsCodeInput v-model="form.smsCode" :phone="form.phone" />
    </el-form>
    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import { reactive, ref } from 'vue';
import { bindPhone } from '@/api/auth';
import SmsCodeInput from '@/components/SmsCodeInput.vue';
import { loadUserInfo, userState } from '@/store/user';

defineProps<{ modelValue: boolean }>();
const emit = defineEmits<{ (e: 'update:modelValue', value: boolean): void }>();

const formRef = ref<FormInstance>();
const submitting = ref(false);
const form = reactive({ phone: '', smsCode: '' });

const rules: FormRules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  smsCode: [{ required: true, message: '请输入短信验证码', trigger: 'blur' }]
};

const submit = async () => {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  submitting.value = true;
  try {
    await bindPhone({ phone: form.phone, smsCode: form.smsCode });
    ElMessage.success('手机号已绑定');
    await loadUserInfo();
    emit('update:modelValue', false);
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    submitting.value = false;
  }
};
</script>

<style scoped>
.bind-tip {
  margin: -6px 0 16px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--portal-text-2);
}
</style>

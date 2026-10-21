<template>
  <div class="auth-page">
    <div class="auth-side">
      <router-link to="/" class="auth-brand"><img :src="logo" alt="" /><span>{{ site.name }}</span></router-link>
      <h2>找回密码<br />用手机号重新设置</h2>
      <ul>
        <li>输入注册或绑定的手机号，接收短信验证码</li>
        <li>设置新密码后，原来的登录状态会自动失效</li>
        <li>没有绑定手机号的账号，请联系运营方重置</li>
      </ul>
    </div>

    <div class="auth-main">
      <div class="auth-card">
        <router-link to="/" class="auth-mobile-brand"><img :src="logo" alt="" /><span>{{ site.name }}</span></router-link>
        <h1>找回密码</h1>
        <p class="muted">通过手机号验证后设置新密码</p>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @keyup.enter="submit">
          <el-form-item prop="phone" label="手机号">
            <el-input v-model="form.phone" placeholder="11 位手机号" maxlength="11" inputmode="numeric" autocomplete="tel" />
          </el-form-item>
          <SmsCodeInput v-model="form.smsCode" :phone="form.phone" />
          <el-form-item prop="password" label="新密码">
            <el-input v-model="form.password" type="password" placeholder="新密码（6-30 个字符）" show-password autocomplete="new-password" />
          </el-form-item>
          <el-form-item prop="confirmPassword" label="确认新密码">
            <el-input v-model="form.confirmPassword" type="password" placeholder="再输入一次" show-password autocomplete="new-password" />
          </el-form-item>
          <el-button type="primary" class="auth-submit" :loading="submitting" @click="submit">重置密码</el-button>
        </el-form>
        <div class="auth-links">
          <span class="muted">想起密码了？</span>
          <router-link to="/login">去登录</router-link>
          <router-link to="/" class="back-home">返回首页</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { resetPassword } from '@/api/auth';
import SmsCodeInput from '@/components/SmsCodeInput.vue';
import { site } from '@/config/site';

const logo = '/brand-symbol.svg';

const router = useRouter();
const formRef = ref<FormInstance>();
const submitting = ref(false);

const form = reactive({
  phone: '',
  smsCode: '',
  password: '',
  confirmPassword: ''
});

const rules: FormRules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  smsCode: [{ required: true, message: '请输入短信验证码', trigger: 'blur' }],
  password: [
    { required: true, message: '请设置新密码', trigger: 'blur' },
    { min: 6, max: 30, message: '密码长度为 6-30 个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== form.password) {
          callback(new Error('两次输入的密码不一致'));
        } else {
          callback();
        }
      },
      trigger: 'blur'
    }
  ]
};

const submit = async () => {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  submitting.value = true;
  try {
    await resetPassword({ phone: form.phone, smsCode: form.smsCode, password: form.password });
    ElMessage.success('密码已重置，请用新密码登录');
    router.replace({ path: '/login', query: { username: form.phone } });
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    submitting.value = false;
  }
};
</script>

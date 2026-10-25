<template>
  <div class="auth-page">
    <div class="auth-side">
      <router-link to="/" class="auth-brand"><img :src="logo" alt="" /><span>{{ site.name }}</span></router-link>
      <h2>注册账号<br />{{ site.auth.registerTitle }}</h2>
      <ul>
        <li>免费注册，加入 {{ site.name }}</li>
        <li v-for="point in site.auth.registerPoints" :key="point">{{ point }}</li>
      </ul>
    </div>

    <div class="auth-main">
      <div class="auth-card">
        <router-link to="/" class="auth-mobile-brand"><img :src="logo" alt="" /><span>{{ site.name }}</span></router-link>
        <h1>注册</h1>
        <p class="muted">用手机号创建账号，一分钟完成</p>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @keyup.enter="submit">
          <el-form-item prop="phone" label="手机号">
            <el-input v-model="form.phone" placeholder="11 位手机号，也是你的登录账号" maxlength="11" inputmode="numeric" autocomplete="tel" />
          </el-form-item>
          <SmsCodeInput v-model="form.smsCode" :phone="form.phone" />
          <el-form-item prop="password" label="设置密码">
            <el-input v-model="form.password" type="password" placeholder="6-30 个字符" show-password autocomplete="new-password" />
          </el-form-item>
          <el-form-item prop="confirmPassword" label="确认密码">
            <el-input v-model="form.confirmPassword" type="password" placeholder="再输入一次" show-password autocomplete="new-password" />
          </el-form-item>
          <div class="auth-agree">
            <el-checkbox v-model="agreed">我已阅读并同意</el-checkbox>
            <router-link to="/agreement" target="_blank">《用户服务协议》</router-link>和<router-link to="/privacy" target="_blank">《隐私政策》</router-link>
          </div>
          <el-button type="primary" class="auth-submit" :loading="submitting" @click="submit">注 册</el-button>
        </el-form>
        <div class="auth-links">
          <span class="muted">已有账号？</span>
          <router-link :to="{ path: '/login', query: { redirect: route.query.redirect } }">去登录</router-link>
          <router-link to="/" class="back-home">返回首页</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import { reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { registerByPhone } from '@/api/auth';
import SmsCodeInput from '@/components/SmsCodeInput.vue';
import { site } from '@/config/site';

const logo = '/brand-symbol.svg';

const route = useRoute();
const router = useRouter();
const formRef = ref<FormInstance>();
const submitting = ref(false);
const agreed = ref(false);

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
    { required: true, message: '请设置密码', trigger: 'blur' },
    { min: 6, max: 30, message: '密码长度为 6-30 个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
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
  if (!agreed.value) {
    ElMessage.warning('请先阅读并勾选同意《用户服务协议》和《隐私政策》');
    return;
  }
  submitting.value = true;
  try {
    await registerByPhone({ phone: form.phone, smsCode: form.smsCode, password: form.password });
    ElMessage.success('注册成功，请登录');
    router.replace({ path: '/login', query: { username: form.phone, redirect: route.query.redirect } });
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    submitting.value = false;
  }
};
</script>

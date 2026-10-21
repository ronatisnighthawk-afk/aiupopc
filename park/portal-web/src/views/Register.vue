<template>
  <div class="auth-page">
    <div class="auth-side">
      <router-link to="/" class="auth-brand"><img :src="logo" alt="" /><span>{{ site.name }}</span></router-link>
      <h2>注册账号<br />开启 AI 时代的创业之路</h2>
      <ul>
        <li>免费注册，加入 {{ site.name }}</li>
        <li>申请入驻、承接需求、办理服务，进度随时可查</li>
        <li>获取 API Key，调用模型广场的全部大模型</li>
      </ul>
    </div>

    <div class="auth-main">
      <div class="auth-card">
        <router-link to="/" class="auth-mobile-brand"><img :src="logo" alt="" /><span>{{ site.name }}</span></router-link>
        <h1>注册</h1>
        <p class="muted">创建一个新账号</p>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @keyup.enter="submit">
          <el-form-item prop="username" label="账号">
            <el-input v-model="form.username" placeholder="账号（2-30 个字符）" autocomplete="username" />
          </el-form-item>
          <el-form-item prop="password" label="密码">
            <el-input v-model="form.password" type="password" placeholder="密码（5-30 个字符）" show-password autocomplete="new-password" />
          </el-form-item>
          <el-form-item prop="confirmPassword" label="确认密码">
            <el-input v-model="form.confirmPassword" type="password" placeholder="确认密码" show-password autocomplete="new-password" />
          </el-form-item>
          <el-form-item v-if="captchaEnabled" prop="code" label="验证码">
            <div class="captcha-row">
              <el-input v-model="form.code" placeholder="验证码" />
              <img v-if="captchaImg" :src="captchaImg" class="captcha-img" alt="验证码" title="看不清？点击刷新" @click="loadCaptcha" @keydown.enter="loadCaptcha" @keyup.enter.stop @keydown.space.prevent="loadCaptcha" role="button" tabindex="0" aria-label="刷新验证码" />
            </div>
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
import { onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { getCaptcha, register } from '@/api/auth';
import { site } from '@/config/site';

const logo = '/brand-symbol.svg';

const route = useRoute();
const router = useRouter();
const formRef = ref<FormInstance>();
const submitting = ref(false);
const captchaEnabled = ref(true);
const captchaImg = ref('');
const agreed = ref(false);

const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  code: '',
  uuid: ''
});

const rules: FormRules = {
  username: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { min: 2, max: 30, message: '账号长度为 2-30 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 5, max: 30, message: '密码长度为 5-30 个字符', trigger: 'blur' }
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
  ],
  code: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
};

const loadCaptcha = async () => {
  try {
    const res = await getCaptcha();
    captchaEnabled.value = res.data.captchaEnabled !== false;
    if (captchaEnabled.value) {
      captchaImg.value = 'data:image/gif;base64,' + res.data.img;
      form.uuid = res.data.uuid;
      form.code = '';
    }
  } catch {
    // 错误信息已由请求工具提示
  }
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
    await register({ username: form.username, password: form.password, code: form.code, uuid: form.uuid });
    ElMessage.success('注册成功，请登录');
    router.replace({ path: '/login', query: { username: form.username, redirect: route.query.redirect } });
  } catch {
    if (captchaEnabled.value) {
      loadCaptcha();
    }
  } finally {
    submitting.value = false;
  }
};

onMounted(loadCaptcha);
</script>

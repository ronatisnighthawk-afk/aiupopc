<template>
  <div class="auth-page">
    <div class="auth-side">
      <router-link to="/" class="auth-brand"><img :src="logo" alt="" /><span>{{ site.name }}</span></router-link>
      <h2>{{ site.name }}<br />让每个超级个体长成一家公司</h2>
      <ul>
        <li>入驻即享算力券、模型券与企业服务</li>
        <li>供需大厅承接真实订单，履约全程留痕</li>
        <li>Token 超市、模型广场、算力超市、智能体广场一站获取</li>
      </ul>
    </div>

    <div class="auth-main">
      <div class="auth-card">
        <router-link to="/" class="auth-mobile-brand"><img :src="logo" alt="" /><span>{{ site.name }}</span></router-link>
        <h1>登录</h1>
        <p class="muted">欢迎回来，请登录你的账号</p>
        <div class="auth-switch" role="tablist">
          <button type="button" role="tab" :aria-selected="mode === 'sms'" :class="{ on: mode === 'sms' }" @click="mode = 'sms'">验证码登录</button>
          <button type="button" role="tab" :aria-selected="mode === 'password'" :class="{ on: mode === 'password' }" @click="mode = 'password'">密码登录</button>
        </div>

        <el-form v-if="mode === 'sms'" ref="smsFormRef" :model="smsForm" :rules="smsRules" label-position="top" size="large" @keyup.enter="submitSms">
          <el-form-item prop="phone" label="手机号">
            <el-input v-model="smsForm.phone" placeholder="11 位手机号" maxlength="11" inputmode="numeric" autocomplete="tel" />
          </el-form-item>
          <SmsCodeInput v-model="smsForm.smsCode" :phone="smsForm.phone" />
          <el-button type="primary" class="auth-submit" :loading="submitting" @click="submitSms">登 录</el-button>
          <p class="auth-hint">没有账号的手机号会提示先注册</p>
        </el-form>

        <el-form v-else ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @keyup.enter="submit">
          <el-form-item prop="username" label="账号或手机号">
            <el-input v-model="form.username" placeholder="账号或手机号" autocomplete="username" />
          </el-form-item>
          <el-form-item prop="password" label="密码">
            <el-input v-model="form.password" type="password" placeholder="密码" show-password autocomplete="current-password" />
          </el-form-item>
          <el-form-item v-if="captchaEnabled" prop="code" label="验证码">
            <div class="captcha-row">
              <el-input v-model="form.code" placeholder="验证码" />
              <img v-if="captchaImg" :src="captchaImg" class="captcha-img" alt="验证码" title="看不清？点击刷新" @click="loadCaptcha" @keydown.enter="loadCaptcha" @keyup.enter.stop @keydown.space.prevent="loadCaptcha" role="button" tabindex="0" aria-label="刷新验证码" />
            </div>
          </el-form-item>
          <el-button type="primary" class="auth-submit" :loading="submitting" @click="submit">登 录</el-button>
          <p class="auth-hint"><router-link to="/reset-password">忘记密码？用手机号找回</router-link></p>
        </el-form>

        <div class="auth-links">
          <span class="muted">还没有账号？</span>
          <router-link :to="{ path: '/register', query: { redirect: route.query.redirect } }">立即注册</router-link>
          <router-link to="/" class="back-home">返回首页</router-link>
        </div>
        <p class="auth-legal">
          登录即表示你同意<router-link to="/agreement" target="_blank">《用户服务协议》</router-link>和<router-link to="/privacy" target="_blank">《隐私政策》</router-link>
        </p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import { onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { getCaptcha } from '@/api/auth';
import SmsCodeInput from '@/components/SmsCodeInput.vue';
import { site } from '@/config/site';
import { login, loginBySms } from '@/store/user';

const logo = '/brand-symbol.svg';

const route = useRoute();
const router = useRouter();
const presetUsername = typeof route.query.username === 'string' ? route.query.username : '';

/** 带着账号跳过来的（刚注册、刚重置密码）直接进密码登录，其他情况默认验证码登录 */
const mode = ref<'sms' | 'password'>(presetUsername ? 'password' : 'sms');
const formRef = ref<FormInstance>();
const smsFormRef = ref<FormInstance>();
const submitting = ref(false);
const captchaEnabled = ref(true);
const captchaImg = ref('');

const form = reactive({
  username: presetUsername,
  password: '',
  code: '',
  uuid: ''
});
const smsForm = reactive({
  phone: /^1[3-9]\d{9}$/.test(presetUsername) ? presetUsername : '',
  smsCode: ''
});

const rules: FormRules = {
  username: [{ required: true, message: '请输入账号或手机号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  code: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
};
const smsRules: FormRules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  smsCode: [{ required: true, message: '请输入短信验证码', trigger: 'blur' }]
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

/** 只允许跳回站内地址 */
const safeRedirect = () => {
  const redirect = route.query.redirect;
  return typeof redirect === 'string' && redirect.startsWith('/') && !redirect.startsWith('//') ? redirect : '/';
};

const submit = async () => {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  submitting.value = true;
  try {
    await login({ username: form.username, password: form.password, code: form.code, uuid: form.uuid });
    ElMessage.success('登录成功');
    router.replace(safeRedirect());
  } catch {
    if (captchaEnabled.value) {
      loadCaptcha();
    }
  } finally {
    submitting.value = false;
  }
};

const submitSms = async () => {
  const valid = await smsFormRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  submitting.value = true;
  try {
    await loginBySms({ phoneNumber: smsForm.phone, smsCode: smsForm.smsCode });
    ElMessage.success('登录成功');
    router.replace(safeRedirect());
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    submitting.value = false;
  }
};

// 切到密码登录时再取图形验证码
watch(mode, value => {
  if (value === 'password' && !captchaImg.value) {
    loadCaptcha();
  }
});

onMounted(() => {
  if (mode.value === 'password') {
    loadCaptcha();
  }
});
</script>

<style scoped>
.auth-switch {
  display: flex;
  gap: 4px;
  margin: 0 0 20px;
  padding: 4px;
  border-radius: 10px;
  background: var(--c-soft, #f2f6ff);
}

.auth-switch button {
  flex: 1;
  padding: 9px 0;
  border: 0;
  border-radius: 8px;
  font: inherit;
  font-size: 14px;
  color: var(--portal-text-2);
  background: transparent;
  cursor: pointer;
}

.auth-switch button.on {
  color: var(--portal-text);
  font-weight: 600;
  background: #fff;
  box-shadow: 0 1px 4px rgba(24, 48, 96, 0.12);
}

.auth-hint {
  margin: 12px 0 0;
  font-size: 13px;
  color: var(--portal-text-3);
}

.auth-hint a {
  color: var(--el-color-primary);
}
</style>

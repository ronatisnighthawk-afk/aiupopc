<template>
  <el-form-item v-if="captchaEnabled" label="图形验证码">
    <div class="captcha-row">
      <el-input v-model="captcha" placeholder="先输入图形验证码" autocomplete="off" />
      <img
        v-if="captchaImg"
        :src="captchaImg"
        class="captcha-img"
        alt="验证码"
        title="看不清？点击刷新"
        role="button"
        tabindex="0"
        aria-label="刷新验证码"
        @click="loadCaptcha"
        @keydown.enter="loadCaptcha"
        @keyup.enter.stop
        @keydown.space.prevent="loadCaptcha"
      />
    </div>
  </el-form-item>
  <el-form-item :prop="prop" label="短信验证码">
    <div class="captcha-row">
      <el-input
        :model-value="modelValue"
        placeholder="6 位验证码"
        maxlength="6"
        inputmode="numeric"
        autocomplete="one-time-code"
        @update:model-value="emit('update:modelValue', String($event))"
      />
      <el-button class="sms-btn" :disabled="countdown > 0" :loading="sending" @click="send">
        {{ countdown > 0 ? `${countdown} 秒后重发` : '获取验证码' }}
      </el-button>
    </div>
    <p v-if="hint" class="sms-hint">{{ hint }}</p>
  </el-form-item>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus';
import { onBeforeUnmount, onMounted, ref } from 'vue';
import { getCaptcha, sendSmsCode } from '@/api/auth';

/** 图形验证码 + 短信验证码两行，放在 el-form 里使用；phone 由父表单传入 */
const props = withDefaults(defineProps<{ modelValue: string; phone: string; prop?: string }>(), { prop: 'smsCode' });
const emit = defineEmits<{ (e: 'update:modelValue', value: string): void }>();

const captchaEnabled = ref(true);
const captchaImg = ref('');
const captcha = ref('');
const uuid = ref('');
const sending = ref(false);
const countdown = ref(0);
const hint = ref('');
let timer: ReturnType<typeof setInterval> | undefined;

const loadCaptcha = async () => {
  try {
    const res = await getCaptcha();
    captchaEnabled.value = res.data.captchaEnabled !== false;
    if (captchaEnabled.value) {
      captchaImg.value = 'data:image/gif;base64,' + res.data.img;
      uuid.value = res.data.uuid;
      captcha.value = '';
    }
  } catch {
    // 错误信息已由请求工具提示
  }
};

const startCountdown = (seconds: number) => {
  countdown.value = seconds;
  timer = setInterval(() => {
    countdown.value -= 1;
    if (countdown.value <= 0 && timer) {
      clearInterval(timer);
      timer = undefined;
    }
  }, 1000);
};

const send = async () => {
  if (!/^1[3-9]\d{9}$/.test(props.phone)) {
    ElMessage.warning('请先输入正确的手机号');
    return;
  }
  if (captchaEnabled.value && !captcha.value) {
    ElMessage.warning('请先输入图形验证码');
    return;
  }
  sending.value = true;
  try {
    const res = await sendSmsCode({ phone: props.phone, code: captcha.value, uuid: uuid.value });
    startCountdown(60);
    if (res.data?.mock && res.data.code) {
      // 短信服务还没开通时的联调模式：验证码直接返回并填入
      emit('update:modelValue', res.data.code);
      hint.value = '测试模式：短信服务尚未开通，验证码已自动填入';
    } else {
      hint.value = `验证码已发送，${res.data?.expireMinutes || 5} 分钟内有效`;
    }
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    sending.value = false;
    // 图形验证码一次性有效，发送后换一张
    if (captchaEnabled.value) {
      loadCaptcha();
    }
  }
};

onMounted(loadCaptcha);
onBeforeUnmount(() => {
  if (timer) {
    clearInterval(timer);
  }
});
</script>

<style scoped>
.sms-btn {
  flex-shrink: 0;
  min-width: 120px;
}

.sms-hint {
  width: 100%;
  margin: 6px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--portal-text-3);
}
</style>

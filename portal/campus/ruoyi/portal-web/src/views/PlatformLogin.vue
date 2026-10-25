<template>
  <div class="sso">
    <div class="sso-card">
      <img src="/brand-symbol.svg" :alt="site.name" />
      <template v-if="error">
        <h2>登录没有成功</h2>
        <p>{{ error }}</p>
        <a :href="retryUrl" class="el-button el-button--primary">重新登录</a>
      </template>
      <template v-else>
        <span class="loader"></span>
        <h2>正在登录{{ site.name }}</h2>
        <p>已在 AIupOPC AI 平台验证身份，一个账号通用全部站点</p>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { site } from '@/config/site';
import { loginByPlatform } from '@/store/user';
import { centralAuthUrl, safeNext } from '@/utils/central';

/**
 * 统一认证的回调页：账号中心（公共 AI 平台）签发的一次性票据带到这里，换成本门户的登录状态后回到原来的页面
 */
const route = useRoute();
const router = useRouter();
const error = ref('');
const next = safeNext(route.query.next);
const retryUrl = centralAuthUrl('login', next);

onMounted(async () => {
  const ticket = String(route.query.ticket || '');
  if (!ticket) {
    error.value = '缺少登录票据，请重新登录';
    return;
  }
  try {
    await loginByPlatform(ticket);
    router.replace(next);
  } catch {
    error.value = '登录票据已失效（2 分钟内有效，只能用一次），请重新登录';
  }
});
</script>

<style scoped>
.sso {
  min-height: 70vh;
  display: grid;
  place-items: center;
  padding: 40px 16px;
}

.sso-card {
  display: grid;
  justify-items: center;
  gap: 12px;
  max-width: 420px;
  padding: 36px 32px;
  text-align: center;
  border-radius: 8px;
  background: #fff;
  border: 1px solid var(--portal-border);
}

.sso-card img {
  width: 64px;
  height: 64px;
}

.sso-card h2 {
  margin: 4px 0 0;
  font-size: 20px;
}

.sso-card p {
  margin: 0;
  color: var(--portal-text-2);
}

.sso-card .el-button {
  text-decoration: none;
  margin-top: 8px;
}

.loader {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: 3px solid var(--el-color-primary-light-7);
  border-top-color: var(--el-color-primary);
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>

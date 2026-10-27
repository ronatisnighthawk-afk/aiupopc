<template>
  <div class="sso">
    <div class="sso-card">
      <img src="/brand-symbol.svg" :alt="site.name" />
      <template v-if="error">
        <h2>无法登录 Token 超市</h2>
        <p>{{ error }}</p>
        <a :href="tokenLoginUrl" class="el-button el-button--primary">回到 Token 超市</a>
      </template>
      <template v-else>
        <span class="loader"></span>
        <h2>正在登录 AIupOPC Token 超市</h2>
        <p>使用你的 {{ site.name }} 账号登录，余额与本站共用</p>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import { site } from '@/config/site';
import { authorizeOidc, tokenLoginUrl } from '../oidc';

/**
 * OIDC 授权页：Token 超市登录页的「用 AIupOPC 账号登录」会把浏览器带到这里
 * （?client_id&redirect_uri&response_type=code&scope&state）。没登录时路由先送去登录页，登录后回到这里。
 * 后端校验应用和回调地址白名单，所以这里不做任意跳转。
 */
const route = useRoute();
const error = ref('');
const param = (name: string) => (typeof route.query[name] === 'string' ? (route.query[name] as string) : '');

onMounted(async () => {
  if (param('response_type') && param('response_type') !== 'code') {
    error.value = '不支持的登录方式';
    return;
  }
  if (!param('client_id') || !param('redirect_uri') || !param('state')) {
    error.value = '登录链接不完整，请回到 Token 超市重新点「用 AIupOPC 账号登录」';
    return;
  }
  try {
    const res = await authorizeOidc({
      clientId: param('client_id'),
      redirectUri: param('redirect_uri'),
      state: param('state'),
      scope: param('scope')
    });
    window.location.replace(res.data.redirect);
  } catch (e) {
    error.value = (e as Error).message || '登录失败，请稍后再试';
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

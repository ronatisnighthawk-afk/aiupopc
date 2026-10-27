<template>
  <div class="sso">
    <div class="sso-card">
      <img src="/brand-symbol.svg" :alt="site.name" />
      <span class="loader"></span>
      <h2>正在进入 AIupOPC Token 超市</h2>
      <p>使用你的 {{ site.name }} 账号一键登录：自己建 Key、看用量、在线体验，余额与本站共用</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue';
import { site } from '@/config/site';
import { authorizeOidc, fetchTokenState, TOKEN_CLIENT_ID, tokenLoginUrl, tokenRedirectUri } from '../oidc';

/**
 * 一键进入 Token 超市（需已登录，路由会先送去登录）：向 new-api 要 state，平台签发授权码，直接跳到 new-api 的回调页完成登录。
 * 任何一步失败都退回 Token 超市登录页，用户在那里点「用 AIupOPC 账号登录」也能进去。
 */
onMounted(async () => {
  try {
    const state = await fetchTokenState();
    const res = await authorizeOidc({ clientId: TOKEN_CLIENT_ID, redirectUri: tokenRedirectUri, state, scope: 'openid profile email' });
    window.location.replace(res.data.redirect);
  } catch {
    window.location.replace(tokenLoginUrl);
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

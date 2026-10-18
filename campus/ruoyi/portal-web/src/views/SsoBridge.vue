<template>
  <div class="sso">
    <div class="sso-card">
      <img :src="logo" :alt="site.name" />
      <template v-if="error">
        <h2>无法进入</h2>
        <p>{{ error }}</p>
        <router-link to="/" class="el-button el-button--primary">返回首页</router-link>
      </template>
      <template v-else>
        <span class="loader"></span>
        <h2>正在进入 {{ targetName }}</h2>
        <p>使用你的校园社区账号登录，无需另外注册</p>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import { getSsoTicket } from '@/api/portal';
import logo from '@/assets/logo.svg';
import { site } from '@/config/site';

const route = useRoute();
const error = ref('');

/** 允许跳转的子系统：只认配置里的地址，防止被拿来做任意跳转 */
const targets: Record<string, { name: string; url: string }> = {
  studio: { name: 'AIGC 创作台', url: site.studioUrl }
};
const target = targets[String(route.query.target || '')];
const targetName = target?.name || '子系统';

onMounted(async () => {
  if (!target || !target.url) {
    error.value = '要进入的系统不存在或尚未开通';
    return;
  }
  const next = String(route.query.next || '/');
  const safeNext = next.startsWith('/') && !next.startsWith('//') ? next : '/';
  try {
    const res = await getSsoTicket();
    const url = `${target.url.replace(/\/$/, '')}/auth/callback?ticket=${encodeURIComponent(res.data.ticket)}&next=${encodeURIComponent(safeNext)}`;
    window.location.replace(url);
  } catch {
    error.value = '登录票据获取失败，请稍后再试';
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
  border-radius: 18px;
  background: #fff;
  border: 1px solid var(--portal-border);
  box-shadow: var(--portal-shadow);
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

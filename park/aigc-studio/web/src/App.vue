<template>
  <div class="shell">
    <aside class="side">
      <router-link to="/" class="logo">
        <img src="/favicon.svg" alt="" />
        <span>
          <b>AIGC 创作平台</b>
          <em>AIupOPC</em>
        </span>
      </router-link>

      <nav class="nav">
        <router-link v-for="item in navItems" :key="item.to" :to="item.to" class="nav-item" :class="{ on: isOn(item) }">
          <span class="nav-icon" v-html="item.icon"></span>
          <span>{{ item.label }}</span>
          <span v-if="item.badge" class="nav-badge">{{ item.badge }}</span>
        </router-link>
      </nav>

      <div class="side-foot">
        <template v-if="state.user">
          <div class="wallet">
            <div class="wallet-row">
              <span class="muted">余额</span>
              <b v-if="state.user.balance">¥{{ yuan(state.user.balance.balance) }}</b>
              <b v-else class="muted">—</b>
            </div>
            <a :href="couponUrl" target="_blank" rel="noopener" class="wallet-link">{{ copy.wallet }} ↗</a>
          </div>
          <div class="me" @click="menuOpen = !menuOpen">
            <span class="avatar">{{ initial }}</span>
            <span class="me-name">
              <b>{{ state.user.nickname }}</b>
              <em>{{ state.user.settled ? copy.settled : copy.member }}</em>
            </span>
            <span class="caret">⌃</span>
            <div v-if="menuOpen" class="menu" @click.stop>
              <router-link to="/usage" @click="menuOpen = false">消耗记录</router-link>
              <a :href="state.portalUrl || '/'" target="_blank" rel="noopener">返回社区门户 ↗</a>
              <button type="button" @click="logout">退出登录</button>
            </div>
          </div>
        </template>
        <a v-else-if="state.ready" :href="loginUrl()" class="btn btn-primary login-btn">使用社区账号登录</a>
      </div>
    </aside>

    <main class="main">
      <div v-if="needLogin" class="gate">
        <div class="gate-card panel">
          <img src="/favicon.svg" alt="" />
          <h2>登录后开始创作</h2>
          <p>使用 {{ copy.brand }}账号一键登录。生成消耗从你自己的账户余额扣除，{{ copy.perk }}。</p>
          <a :href="loginUrl()" class="btn btn-primary btn-lg">使用社区账号登录</a>
          <router-link to="/" class="btn btn-ghost">先逛逛灵感广场</router-link>
        </div>
      </div>
      <router-view v-else-if="state.ready || !route.meta.auth" />
    </main>

    <div class="toasts">
      <div v-for="t in state.toasts" :key="t.id" class="toast" :class="t.type">{{ t.message }}</div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { api, loginUrl } from './api';
import { copy, loadMe, loadModels, state, toast, yuan } from './store';

const route = useRoute();
const router = useRouter();
const menuOpen = ref(false);

const icon = path =>
  `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">${path}</svg>`;

const nav = [
  { to: '/', label: '灵感广场', icon: icon('<path d="M12 3l2.6 5.6 6.1.7-4.5 4.2 1.2 6L12 16.6 6.6 19.5l1.2-6L3.3 9.3l6.1-.7z"/>') },
  { to: '/create', label: '视频生成', icon: icon('<rect x="3" y="5" width="13" height="14" rx="2"/><path d="M16 10l5-3v10l-5-3"/>') },
  { to: '/storyboard', label: '分镜创作', icon: icon('<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M3 10h18M9 4v16M15 4v16"/>') },
  { to: '/works', label: '我的作品', icon: icon('<path d="M4 6h16M4 12h16M4 18h10"/>') },
  { to: '/assets', label: '素材库', icon: icon('<rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="9" cy="9" r="2"/><path d="M21 15l-5-5L5 21"/>') }
];

// 管理员多一项「作品审核」，角标是待审核数量
const navItems = computed(() =>
  state.user?.admin
    ? [
        ...nav,
        {
          to: '/review',
          label: '作品审核',
          badge: state.user.pending_reviews || 0,
          icon: icon('<path d="M9 11l3 3 8-8"/><path d="M20 12v7a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h9"/>')
        }
      ]
    : nav
);

const isOn = item => (item.to === '/' ? route.path === '/' : route.path.startsWith(item.to));
const needLogin = computed(() => state.ready && route.meta.auth && !state.user);
const initial = computed(() => (state.user?.nickname || 'A').trim().slice(0, 1).toUpperCase());
const couponUrl = computed(() => `${state.portalUrl || ''}/user?tab=dev`);

const logout = async () => {
  menuOpen.value = false;
  try {
    await api.post('/api/logout');
  } finally {
    state.user = null;
    router.push('/');
    toast('已退出登录');
  }
};

onMounted(async () => {
  const params = new URLSearchParams(window.location.search);
  if (params.get('login_error')) {
    toast(params.get('login_error'), 'error');
    router.replace({ path: route.path });
  }
  window.addEventListener('studio:unauthorized', () => {
    state.user = null;
  });
  document.addEventListener('click', () => (menuOpen.value = false));
  await loadMe();
  loadModels().catch(() => {});
});
</script>

<style scoped>
.shell {
  display: flex;
  min-height: 100vh;
}

.side {
  position: sticky;
  top: 0;
  display: flex;
  flex-direction: column;
  width: 220px;
  height: 100vh;
  flex-shrink: 0;
  padding: 18px 14px;
  border-right: 1px solid var(--line);
  background: linear-gradient(180deg, #0f121a, #0b0d12);
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 4px 8px 22px;
}

.logo img {
  width: 36px;
  height: 36px;
  border-radius: 10px;
}

.logo span {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.logo b {
  font-size: 15px;
  letter-spacing: 1px;
}

.logo em {
  font-style: normal;
  font-size: 11px;
  color: var(--text-3);
}

.nav {
  display: grid;
  gap: 4px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 42px;
  padding: 0 12px;
  border-radius: 10px;
  color: var(--text-2);
  transition: background 0.15s, color 0.15s;
}

.nav-item:hover {
  background: rgba(255, 255, 255, 0.04);
  color: var(--text);
}

.nav-item.on {
  background: linear-gradient(90deg, rgba(79, 140, 255, 0.18), rgba(31, 209, 178, 0.06));
  color: #fff;
}

.nav-badge {
  margin-left: auto;
  min-width: 18px;
  padding: 0 6px;
  border-radius: 9px;
  font-size: 11px;
  line-height: 18px;
  text-align: center;
  color: #fff;
  background: #f0603c;
}

.nav-icon {
  width: 20px;
  height: 20px;
  display: inline-flex;
}

.nav-icon :deep(svg) {
  width: 20px;
  height: 20px;
}

.side-foot {
  margin-top: auto;
  display: grid;
  gap: 10px;
}

.wallet {
  padding: 12px;
  border-radius: 12px;
  border: 1px solid var(--line);
  background: var(--panel);
}

.wallet-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}

.wallet-row b {
  font-size: 18px;
  background: var(--brand-grad);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.wallet-link {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  color: var(--brand);
}

.me {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px;
  border-radius: 12px;
  cursor: pointer;
}

.me:hover {
  background: rgba(255, 255, 255, 0.04);
}

.avatar {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 50%;
  font-weight: 700;
  background: var(--brand-grad);
}

.me-name {
  display: flex;
  flex: 1;
  min-width: 0;
  flex-direction: column;
  line-height: 1.3;
}

.me-name b {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 13px;
}

.me-name em {
  font-style: normal;
  font-size: 11px;
  color: var(--text-3);
}

.caret {
  color: var(--text-3);
  font-size: 12px;
}

.menu {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 54px;
  display: grid;
  padding: 6px;
  border-radius: 12px;
  border: 1px solid var(--line-2);
  background: var(--panel-2);
  box-shadow: var(--shadow);
}

.menu a,
.menu button {
  padding: 9px 10px;
  border: none;
  border-radius: 8px;
  background: none;
  text-align: left;
  font-size: 13px;
  color: var(--text-2);
}

.menu a:hover,
.menu button:hover {
  background: rgba(255, 255, 255, 0.06);
  color: #fff;
}

.login-btn {
  width: 100%;
}

.main {
  flex: 1;
  min-width: 0;
}

.gate {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 20px;
}

.gate-card {
  max-width: 420px;
  padding: 36px 32px;
  text-align: center;
  display: grid;
  justify-items: center;
  gap: 12px;
}

.gate-card img {
  width: 56px;
  height: 56px;
  border-radius: 16px;
}

.gate-card h2 {
  margin: 6px 0 0;
}

.gate-card p {
  margin: 0 0 8px;
  line-height: 1.8;
  color: var(--text-2);
}

.toasts {
  position: fixed;
  top: 18px;
  left: 50%;
  z-index: 1000;
  display: grid;
  gap: 8px;
  transform: translateX(-50%);
  pointer-events: none;
}

.toast {
  min-width: 220px;
  max-width: 520px;
  padding: 10px 16px;
  border-radius: 10px;
  text-align: center;
  font-size: 13px;
  background: rgba(30, 36, 52, 0.96);
  border: 1px solid var(--line-2);
  box-shadow: var(--shadow);
}

.toast.error {
  border-color: rgba(255, 107, 107, 0.5);
  color: #ffd2d2;
}

.toast.success {
  border-color: rgba(46, 211, 154, 0.5);
}

@media (max-width: 760px) {
  .shell {
    flex-direction: column;
  }

  .side {
    position: fixed;
    top: auto;
    bottom: 0;
    left: 0;
    right: 0;
    z-index: 50;
    width: auto;
    height: 60px;
    flex-direction: row;
    padding: 0;
    border-right: none;
    border-top: 1px solid var(--line);
  }

  .logo,
  .side-foot {
    display: none;
  }

  .nav {
    flex: 1;
    grid-auto-flow: column;
    gap: 0;
  }

  .nav-item {
    flex-direction: column;
    justify-content: center;
    gap: 2px;
    height: 60px;
    border-radius: 0;
    font-size: 11px;
  }
}
</style>

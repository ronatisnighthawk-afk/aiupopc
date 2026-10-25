<template>
  <div class="shell">
    <a href="#studio-main" class="skip-link">跳到创作内容</a>
    <header class="mobile-head">
      <router-link to="/" class="mobile-brand"><img src="/brand-symbol.svg" alt="" /><span><b>AIup<span>OPC</span></b><em>AIGC 创作台</em></span></router-link>
      <router-link v-if="state.user" to="/usage" class="mobile-account" :title="state.user.nickname">{{ state.user.nickname }} · 账户</router-link>
      <a v-else-if="state.ready" :href="loginUrl()" class="btn btn-primary btn-sm">登录</a>
    </header>
    <aside class="side">
      <router-link to="/" class="logo">
        <img src="/brand-symbol.svg" alt="" />
        <span>
          <b>AIup<span>OPC</span></b>
          <em>AIGC 创作台 · {{ copy.label }}</em>
        </span>
      </router-link>

      <div class="nav-label">创作工作区</div>
      <nav class="nav" aria-label="创作任务">
        <router-link v-for="item in navItems" :key="item.to" :to="item.to" class="nav-item" :class="{ on: isOn(item) }">
          <span class="nav-icon" aria-hidden="true" v-html="item.icon"></span>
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
          <div class="me" @keydown.esc="menuOpen = false">
            <button class="account-trigger" type="button" :aria-expanded="menuOpen" aria-controls="studio-account-menu" @click.stop="menuOpen = !menuOpen">
            <span class="avatar">{{ initial }}</span>
            <span class="me-name">
              <b>{{ state.user.nickname }}</b>
              <em>{{ state.user.settled ? copy.settled : copy.member }}</em>
            </span>
            <span class="caret">⌃</span>
            </button>
            <div v-if="menuOpen" id="studio-account-menu" class="menu" @click.stop>
              <router-link to="/usage" @click="menuOpen = false">消耗记录</router-link>
              <a :href="state.portalUrl || '/'" target="_blank" rel="noopener">{{ copy.back }} ↗</a>
              <button type="button" @click="logout">退出登录</button>
            </div>
          </div>
        </template>
        <a v-else-if="state.ready" :href="loginUrl()" class="btn btn-primary login-btn">使用{{ copy.account }}登录</a>
      </div>
    </aside>

    <main id="studio-main" class="main" tabindex="-1">
      <header class="workspace-head">
        <span class="workspace-path">AIGC 创作台 <span aria-hidden="true">/</span> <b>{{ route.meta.title }}</b></span>
        <div class="workspace-links"><span class="edition">{{ copy.label }}</span><a v-if="state.portalUrl" :href="state.portalUrl" target="_blank" rel="noopener">{{ copy.back }} ↗</a><router-link v-if="state.user" to="/usage" class="usage-link">账户与消耗</router-link><button v-if="state.user" type="button" class="mobile-logout" @click="logout">退出登录</button></div>
      </header>
      <div v-if="needLogin" class="gate">
        <div class="gate-card panel">
          <img src="/brand-symbol.svg" alt="" />
          <h2>登录后开始创作</h2>
          <p>使用 {{ copy.brand }}账号一键登录。生成消耗从你自己的账户余额扣除，{{ copy.perk }}。</p>
          <a :href="loginUrl()" class="btn btn-primary btn-lg">使用{{ copy.account }}登录</a>
          <router-link to="/" class="btn btn-ghost">先逛逛灵感广场</router-link>
        </div>
      </div>
      <router-view v-else-if="state.ready || !route.meta.auth" />
    </main>

    <div class="toasts" aria-live="polite" aria-atomic="false">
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
.shell { display: flex; min-height: 100vh; }
.mobile-head { display: none; }
.mobile-logout { display: none; }
.side { position: sticky; top: 0; display: flex; flex-direction: column; width: 224px; height: 100vh; height: 100dvh; flex-shrink: 0; padding: 24px 16px 16px; background: var(--nav-bg); color: var(--nav-text); border-right: 1px solid var(--line); }
.logo { display: flex; align-items: center; gap: 12px; padding: 0 8px 28px; }
.logo img { width: 36px; height: 36px; flex-shrink: 0; }
.logo > span { display: flex; flex-direction: column; gap: 5px; line-height: 1.3; }
.logo b { color: var(--text); font-size: 22px; font-weight: 600; letter-spacing: -.7px; }
.logo b span { font-weight: 450; }
.logo em { font-style: normal; font-size: 11px; color: var(--nav-muted); }
.nav-label { padding: 8px 12px 12px; color: var(--nav-muted); font-size: 11px; letter-spacing: 1px; }
.nav { display: grid; gap: 4px; }
.nav-item { position: relative; display: flex; align-items: center; gap: 12px; min-height: 44px; padding: 10px 12px; border-radius: 6px; color: var(--nav-text); transition: background .15s, color .15s; }
.nav-item:hover { background: #ECEFE7; color: var(--text); }
.nav-item.on { background: var(--nav-active); color: var(--brand); font-weight: 500; }
.nav-item.on::before { content: ''; position: absolute; width: 3px; height: 20px; left: 0; top: 50%; transform: translateY(-50%); border-radius: 2px; background: var(--brand-coral); }
.nav-badge { margin-left: auto; min-width: 20px; padding: 1px 6px; border-radius: 10px; font-size: 11px; line-height: 18px; text-align: center; color: #FFF; background: var(--danger); }
.nav-icon, .nav-icon :deep(svg) { width: 20px; height: 20px; display: inline-flex; flex-shrink: 0; }
.side-foot { margin-top: auto; display: grid; gap: 12px; padding-top: 24px; }
.wallet { padding: 14px 12px; border: 1px solid var(--line); border-radius: 8px; background: #FDFBF6; }
.wallet-row { display: flex; align-items: baseline; justify-content: space-between; }
.wallet .muted { color: var(--nav-muted); font-size: 12px; }
.wallet-row b { font-size: 21px; font-weight: 500; color: var(--text); font-variant-numeric: tabular-nums; }
.wallet-link { display: block; margin-top: 8px; font-size: 12px; color: var(--brand); text-decoration: underline; text-underline-offset: 3px; }
.me { position: relative; }
.account-trigger { display: flex; align-items: center; width: 100%; gap: 10px; padding: 8px; border: 0; border-radius: 6px; color: var(--nav-text); background: transparent; text-align: left; }
.account-trigger:hover { background: var(--nav-active); }
.avatar { width: 34px; height: 34px; display: grid; place-items: center; flex-shrink: 0; border-radius: 50%; font-weight: 500; background: var(--teal-soft); color: var(--brand-2); }
.me-name { display: flex; flex: 1; min-width: 0; flex-direction: column; line-height: 1.4; gap: 2px; }
.me-name b { overflow: hidden; white-space: nowrap; text-overflow: ellipsis; font-size: 13px; font-weight: 500; }
.me-name em { font-style: normal; font-size: 11px; color: var(--nav-muted); }
.caret { color: var(--nav-muted); font-size: 12px; }
.menu { position: absolute; left: 0; right: 0; bottom: 60px; z-index: 30; display: grid; padding: 6px; border-radius: 8px; border: 1px solid var(--line); background: var(--panel); box-shadow: var(--shadow); }
.menu a, .menu button { padding: 10px; border: none; border-radius: 4px; background: none; text-align: left; font-size: 13px; color: var(--text-2); }
.menu a:hover, .menu button:hover { background: var(--brand-soft); color: var(--brand); }
.login-btn { width: 100%; font-size: 13px; }
.main { flex: 1; min-width: 0; }
.workspace-head { display: flex; align-items: center; justify-content: space-between; gap: 16px; min-height: 64px; padding: 14px 32px; border-bottom: 1px solid var(--line); background: var(--bg); }
.workspace-path { display: flex; align-items: center; gap: 12px; color: var(--text-3); font-size: 13px; }
.workspace-path b { color: var(--text); font-weight: 500; }
.workspace-links { display: flex; align-items: center; gap: 20px; font-size: 12px; color: var(--text-2); }
.workspace-links a:hover { color: var(--brand); text-decoration: underline; text-underline-offset: 3px; }
.edition { border-left: 1px solid var(--line); padding-left: 16px; color: var(--brand-2); }
.gate { min-height: calc(100vh - 72px); display: grid; place-items: center; padding: 32px 20px; }
.gate-card { max-width: 460px; padding: 40px 32px; text-align: center; display: grid; justify-items: center; gap: 12px; }
.gate-card img { width: 56px; height: 56px; margin-bottom: 8px; }
.gate-card h2 { margin: 0; font-size: 24px; font-weight: 600; }
.gate-card p { margin: 0 0 12px; line-height: 1.8; color: var(--text-2); }
.toasts { position: fixed; top: 18px; left: 50%; z-index: 1000; display: grid; gap: 8px; width: max-content; max-width: calc(100vw - 32px); transform: translateX(-50%); pointer-events: none; }
.toast { min-width: 220px; max-width: 520px; padding: 12px 18px; border-radius: 8px; text-align: center; font-size: 13px; background: var(--panel); color: var(--text); border: 1px solid var(--line); box-shadow: var(--shadow); overflow-wrap: anywhere; }
.toast.error { border-color: #EDBFC1; color: var(--danger); background: #FFF7F7; }
.toast.success { border-color: #BCDDD0; color: var(--ok); background: #F2FAF6; }
.side :focus-visible { outline-color: var(--brand); }
@media (max-width: 1100px) { .workspace-head { padding-inline: 24px; } .workspace-links { gap: 12px; } }
@media (max-width: 760px) {
  .shell { display: block; }
  .mobile-head { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 14px 16px; min-height: 72px; background: var(--bg); }
  .mobile-brand { display: flex; align-items: center; gap: 10px; flex-shrink: 0; }
  .mobile-brand img { width: 32px; height: 32px; }
  .mobile-brand > span { display: grid; line-height: 1.35; gap: 2px; }
  .mobile-brand b { font-size: 17px; font-weight: 600; }
  .mobile-brand b span { font-weight: 450; }
  .mobile-brand em { font-size: 11px; font-style: normal; color: var(--text-3); }
  .mobile-account { min-width: 0; max-width: 46%; padding: 8px 0; color: var(--brand); font-size: 12px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .side { position: static; display: block; width: auto; height: auto; padding: 4px 8px; border: 0; border-block: 1px solid var(--line); }
  .logo, .side-foot, .nav-label { display: none; }
  .nav { display: flex; gap: 4px; overflow-x: auto; scrollbar-width: none; }
  .nav::-webkit-scrollbar { display: none; }
  .nav-item { min-height: 48px; flex: 0 0 auto; flex-direction: row; gap: 8px; padding: 10px 12px; font-size: 13px; }
  .nav-item.on::before { width: 20px; height: 2px; left: 50%; top: auto; bottom: 3px; transform: translateX(-50%); }
  .nav-icon, .nav-icon :deep(svg) { width: 18px; height: 18px; }
  .workspace-head { min-height: 48px; padding: 10px 16px; gap: 12px; flex-wrap: wrap; }
  .workspace-links { gap: 12px; }
  .workspace-links .edition { border: 0; padding: 0; }
  .workspace-links .usage-link { display: none; }
  .mobile-logout { display: inline-block; padding: 6px 0; border: 0; color: var(--text-2); background: transparent; font-size: 12px; }
  .workspace-path { font-size: 12px; gap: 8px; }
  .gate { min-height: calc(100vh - 176px); }
  .gate-card { padding: 28px 20px; }
}
</style>


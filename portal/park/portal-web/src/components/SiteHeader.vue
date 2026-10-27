<template>
  <header class="site-header" @keydown.esc="closeMenu">
    <div class="container header-inner">
      <router-link to="/" class="brand" @click="closeMenu">
        <img :src="logo" class="brand-logo" :alt="site.name" />
        <span class="brand-text">
          <b><i class="brand-ai">AI</i>up<span>OPC</span></b>
          <em>创新社区</em>
        </span>
        <span class="edition">园区社区</span>
      </router-link>

      <nav id="portal-navigation" class="nav" :class="{ open: menuOpen }" aria-label="主导航">
        <template v-for="item in navItems" :key="item.label">
          <div
            v-if="item.children"
            class="nav-group"
            :class="{ active: isGroupActive(item), expanded: expanded === item.label }"
          >
            <button type="button" class="nav-link" :aria-expanded="expanded === item.label" @click="toggleGroup(item.label)">
              {{ item.label }}<i class="caret"></i>
            </button>
            <div class="nav-dropdown">
              <component
                :is="child.href ? 'a' : 'router-link'"
                v-for="child in item.children"
                :key="child.label"
                v-bind="child.href ? { href: child.href, target: '_blank', rel: 'noopener' } : { to: child.path }"
                class="dropdown-item"
                @click="closeMenu"
              >
                <span class="dropdown-icon"><XaIcon :name="child.icon" /></span>
                <span class="dropdown-text">
                  <b>{{ child.label }}{{ child.href ? ' ↗' : '' }}</b>
                  <small>{{ child.desc }}</small>
                </span>
              </component>
            </div>
          </div>
          <router-link
            v-else
            :to="item.path || '/'"
            class="nav-link"
            :class="{ active: isActive(item.path || '/') }"
            @click="closeMenu"
          >
            {{ item.label }}
          </router-link>
        </template>
        <router-link v-if="!userState.token" to="/settle" class="nav-link mobile-join" @click="closeMenu">申请入驻</router-link>
      </nav>

      <div class="header-actions">
        <MessageBell />
        <el-dropdown v-if="userState.token" trigger="click" @command="onCommand">
          <span class="user-trigger">
            <span class="user-avatar">{{ initialOf(userState.nickName || userState.userName || 'U') }}</span>
            <span class="user-name">{{ userState.nickName || userState.userName || '我的账号' }}</span>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="user">个人中心</el-dropdown-item>
              <el-dropdown-item command="settle">我的入驻</el-dropdown-item>
              <el-dropdown-item command="portfolio">能力主页与作品</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <template v-else>
          <el-button text @click="goLogin">登录</el-button>
          <el-button type="primary" @click="router.push('/settle')">申请入驻</el-button>
        </template>
        <button class="menu-toggle" type="button" :aria-label="menuOpen ? '关闭菜单' : '打开菜单'" :aria-expanded="menuOpen" aria-controls="portal-navigation" @click="menuOpen = !menuOpen"><span class="menu-lines" aria-hidden="true"></span></button>
      </div>
    </div>
  </header>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus';
import { ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import MessageBell from '@/components/MessageBell.vue';
import XaIcon from '@/components/XaIcon.vue';
import { site } from '@/config/site';
import { logout, userState } from '@/store/user';
import { initialOf } from '@/utils/format';

const logo = '/brand-symbol.svg';

interface NavChild {
  path: string;
  /** 站外链接（新窗口打开） */
  href?: string;
  label: string;
  desc: string;
  icon: string;
}

interface NavItem {
  label: string;
  path?: string;
  children?: NavChild[];
}

const route = useRoute();
const router = useRouter();
const menuOpen = ref(false);
const expanded = ref('');

const navItems: NavItem[] = [
  { label: '首页', path: '/' },
  { label: '供需大厅', path: '/market' },
  { label: '服务大厅', path: '/services' },
  {
    label: 'AI 能力中心',
    children: [
      { path: '/office', label: 'AI 办公', desc: '办公智能体选型、试用、开通与培训', icon: 'job' },
      { path: '/developer', label: '模型 API', desc: '统一接口调用主流大模型，按量计费，可抵扣模型券', icon: 'developer' },
      { path: '/models', label: '模型广场', desc: '文本、多模态、图像、视频模型一站选型', icon: 'model' },
      { path: '/compute', label: '算力超市', desc: 'GPU 算力按需申领，可抵扣算力券', icon: 'compute' },
      { path: '/agents', label: '智能体广场', desc: '业务智能体（数字员工）开箱即用', icon: 'agent' },
      ...(site.studioUrl
        ? [{ path: '', href: site.studioUrl, label: 'AIGC 创作平台', desc: '文生视频、图生视频，商品与内容素材', icon: 'bulb' }]
        : [])
    ]
  },
  { label: '政策服务', path: '/policy' },
  { label: '活动培训', path: '/activities' },
  { label: '案例与作品', children: [
    { path: '/cases', label: '社区案例', desc: '查看社区发布的案例内容', icon: 'flag' },
    { path: '/works', label: '作品展厅', desc: '浏览作品，发现合作方向', icon: 'bulb' }
  ] },
  { label: '关于社区', path: '/about' }
];

const isActive = (path: string) => (path === '/' ? route.path === '/' : route.path.startsWith(path));

const isGroupActive = (item: NavItem) =>
  (item.children || []).some(child => !!child.path && !child.path.includes('?') && isActive(child.path));

const toggleGroup = (label: string) => {
  expanded.value = expanded.value === label ? '' : label;
};

const closeMenu = () => {
  menuOpen.value = false;
  expanded.value = '';
};

watch(() => route.fullPath, closeMenu);

const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } });

const onCommand = async (command: string) => {
  const pages: Record<string, string> = { user: '/user', settle: '/settle', portfolio: '/portfolio' };
  if (pages[command]) {
    router.push(pages[command]);
    return;
  }
  await logout();
  ElMessage.success('已退出登录');
  if (route.meta.auth) {
    router.push('/');
  }
};
</script>

<style scoped>
.site-header { position: sticky; top: 0; z-index: 100; background: var(--portal-bg); border-bottom: 1px solid var(--portal-border); }
.header-inner { height: 76px; display: flex; align-items: center; gap: 24px; }
.brand { display: flex; align-items: center; gap: 10px; flex-shrink: 0; }
.brand-logo { display: block; height: 36px; width: 36px; }
.brand-text { display: flex; flex-direction: column; gap: 2px; line-height: 1.25; }
.brand-text b { font-size: 22px; letter-spacing: -.7px; color: var(--portal-text); line-height: 1.2; }
.brand-text b span { font-weight: 450; }
/* 「AI」用衬线字体：无衬线里大写 I 和小写 l 分不清，会被读成 Alup */
.brand-text b .brand-ai { font-style: normal; font-family: Georgia, "Times New Roman", "Noto Serif", "Songti SC", SimSun, serif; font-weight: 700; letter-spacing: -.2px; color: var(--c-primary); }
.brand-text em { display: none; }
.edition { font-size: 11px; color: var(--portal-text-2); padding-left: 12px; border-left: 1px solid #b6c0bd; white-space: nowrap; }
.nav { flex: 1; display: flex; align-items: center; justify-content: center; gap: 0; min-width: 0; }
.nav-link { position: relative; display: inline-flex; align-items: center; height: 76px; padding: 0 10px; border: none; background: none; font: inherit; font-size: 14px; color: var(--portal-text-2); white-space: nowrap; cursor: pointer; }
.nav-link::after { content: ''; position: absolute; left: 10px; right: 10px; bottom: 0; height: 3px; background: var(--primary); transform: scaleX(0); transition: transform 160ms; }
.nav-link:hover, .nav-link.active, .nav-group.active > .nav-link { color: var(--primary); }
.nav-link.active, .nav-group.active > .nav-link { font-weight: 600; }
.nav-link.active::after, .nav-group.active > .nav-link::after { transform: scaleX(1); }
.caret { width: 6px; height: 6px; margin-left: 6px; border-right: 1.5px solid currentColor; border-bottom: 1.5px solid currentColor; transform: rotate(45deg) translateY(-2px); }
.nav-group { position: relative; }
.nav-dropdown { display: none; position: absolute; top: 69px; left: 50%; width: 320px; padding: 8px; transform: translateX(-50%); background: #fffdf9; border: 1px solid var(--portal-border); border-radius: 10px; box-shadow: var(--portal-shadow); }
.nav-group:hover .nav-dropdown, .nav-group:focus-within .nav-dropdown, .nav-group.expanded .nav-dropdown { display: grid; gap: 2px; }
.dropdown-item { display: flex; align-items: center; gap: 12px; padding: 12px; border-radius: 6px; }
.dropdown-item:hover { background: var(--primary-soft); }
.dropdown-icon { width: 36px; height: 36px; display: grid; place-items: center; flex-shrink: 0; border-radius: 6px; font-size: 20px; color: var(--primary); background: var(--primary-soft); }
.dropdown-text { display: flex; flex-direction: column; gap: 3px; }
.dropdown-text b { font-size: 14px; color: var(--portal-text); }
.dropdown-text small { font-size: 12px; color: var(--portal-text-3); line-height: 1.5; }
.header-actions { display: flex; align-items: center; gap: 8px; flex-shrink: 0; }
.user-trigger { display: flex; align-items: center; gap: 8px; min-height: 40px; cursor: pointer; }
.user-avatar { width: 32px; height: 32px; display: grid; place-items: center; border-radius: 50%; font-size: 13px; font-weight: 600; color: var(--primary); background: var(--primary-soft); }
.user-name { max-width: 100px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 14px; }
.mobile-join { display: none; }
.menu-toggle { display: none; width: 44px; height: 44px; align-items: center; justify-content: center; border: 1px solid var(--portal-border); border-radius: 6px; background: transparent; color: var(--portal-text); cursor: pointer; }
.menu-lines, .menu-lines::before, .menu-lines::after { display: block; width: 18px; height: 2px; background: currentColor; position: relative; }
.menu-lines::before, .menu-lines::after { content: ''; position: absolute; left: 0; }
.menu-lines::before { top: -6px; }
.menu-lines::after { top: 6px; }
@media (max-width: 1260px) {
  .header-inner { gap: 16px; }
  .nav-link { padding: 0 8px; font-size: 13px; }
  .brand-text em { display: none; }
}
@media (max-width: 1140px) {
  .header-inner { justify-content: space-between; }
  .nav { display: none; position: absolute; top: 76px; left: 0; right: 0; flex-direction: column; align-items: stretch; max-height: calc(100dvh - 76px); overflow-y: auto; padding: 12px 24px 20px; background: var(--portal-bg); border-bottom: 1px solid var(--portal-border); box-shadow: var(--portal-shadow); }
  .nav.open { display: flex; }
  .nav-link { width: 100%; height: 48px; padding: 0 12px; font-size: 15px; justify-content: space-between; border-radius: 6px; }
  .nav-link.active, .nav-group.active > .nav-link { background: var(--primary-soft); }
  .nav-link::after { display: none; }
  .nav-dropdown, .nav-group:hover .nav-dropdown, .nav-group:focus-within .nav-dropdown { display: none; position: static; width: auto; transform: none; padding: 4px 0 8px 12px; border: none; box-shadow: none; }
  .nav-group.expanded .nav-dropdown { display: grid; }
  .menu-toggle { display: inline-flex; }
}
@media (max-width: 600px) {
  .header-inner { height: 68px; gap: 8px; padding-left: 16px; padding-right: 16px; }
  .brand { gap: 7px; }
  .brand-logo { width: 32px; height: 32px; }
  .brand-text b { font-size: 17px; }
  .edition { font-size: 10px; padding-left: 7px; }
  .header-actions { gap: 2px; }
  .header-actions > .el-button { padding-left: 10px; padding-right: 10px; }
  .header-actions > .el-button--primary { display: none; }
  .user-name { display: none; }
  .mobile-join { display: flex; color: var(--primary); font-weight: 600; }
  .nav { top: 68px; max-height: calc(100dvh - 68px); padding-left: 16px; padding-right: 16px; }
}
</style>

<template>
  <header class="site-header">
    <div class="container header-inner">
      <router-link to="/" class="brand" @click="closeMenu">
        <img :src="logo" class="brand-logo" :alt="site.name" />
        <span class="brand-text">
          <b>{{ site.nameLines[0] }}</b>
          <em>{{ site.nameLines[1] }}</em>
        </span>
      </router-link>

      <nav class="nav" :class="{ open: menuOpen }">
        <template v-for="item in navItems" :key="item.label">
          <div
            v-if="item.children"
            class="nav-group"
            :class="{ active: isGroupActive(item), expanded: expanded === item.label }"
          >
            <button type="button" class="nav-link" @click="toggleGroup(item.label)">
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
      </nav>

      <div class="header-actions">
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
          <el-button type="primary" @click="router.push('/settle')">立即入驻</el-button>
        </template>
        <button class="menu-toggle" type="button" aria-label="打开菜单" @click="menuOpen = !menuOpen">☰</button>
      </div>
    </div>
  </header>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus';
import { ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import logo from '@/assets/logo.svg';
import XaIcon from '@/components/XaIcon.vue';
import { site } from '@/config/site';
import { logout, userState } from '@/store/user';
import { initialOf } from '@/utils/format';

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
  { label: '服务大厅', path: '/services' },
  { label: '政策服务', path: '/policy' },
  { label: '供需大厅', path: '/market' },
  {
    label: 'AI 能力中心',
    children: [
      { path: '/developer', label: 'Token 超市', desc: '统一接口调用主流大模型，按量计费，可抵扣模型券', icon: 'developer' },
      { path: '/models', label: '模型广场', desc: '文本、多模态、图像、视频模型一站选型', icon: 'model' },
      { path: '/compute', label: '算力超市', desc: 'GPU 算力按需申领，可抵扣算力券', icon: 'compute' },
      { path: '/agents', label: '智能体广场', desc: '业务智能体（数字员工）开箱即用', icon: 'agent' },
      ...(site.studioUrl
        ? [{ path: '', href: site.studioUrl, label: 'AIGC 创作平台', desc: '文生视频、图生视频，商品与内容素材', icon: 'bulb' }]
        : [])
    ]
  },
  { label: '活动培训', path: '/activities' },
  { label: '成果案例', path: '/cases' },
  { label: '关于平台', path: '/about' }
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
.site-header {
  position: sticky;
  top: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.97);
  backdrop-filter: saturate(180%) blur(10px);
  border-bottom: 1px solid var(--portal-border);
}

.site-header::before {
  content: '';
  display: block;
  height: 3px;
  background: linear-gradient(90deg, var(--c-primary-deep), var(--c-primary) 45%, var(--c-accent) 75%, var(--c-mint));
}

.header-inner {
  height: 72px;
  display: flex;
  align-items: center;
  gap: 24px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.brand-logo {
  display: block;
  height: 48px;
  width: auto;
}

.brand-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding-left: 10px;
  line-height: 1.25;
  border-left: 1px solid var(--portal-border);
}

.brand-text b {
  font-family: var(--portal-display);
  font-size: 16px;
  letter-spacing: 1px;
  color: var(--portal-text);
}

.brand-text em {
  font-style: normal;
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.5px;
  color: var(--c-primary);
}

.nav {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
}

.nav-link {
  position: relative;
  display: inline-flex;
  align-items: center;
  height: 72px;
  padding: 0 11px;
  border: none;
  background: none;
  font: inherit;
  font-size: 15px;
  color: var(--portal-text);
  white-space: nowrap;
  cursor: pointer;
}

.nav-link::after {
  content: '';
  position: absolute;
  left: 11px;
  right: 11px;
  bottom: 16px;
  height: 2px;
  background: var(--c-primary);
  transform: scaleX(0);
  transition: transform 0.2s;
}

.nav-link:hover,
.nav-link.active,
.nav-group.active > .nav-link {
  color: var(--c-primary);
}

.nav-link.active,
.nav-group.active > .nav-link {
  font-weight: 600;
}

.nav-link.active::after,
.nav-group.active > .nav-link::after {
  transform: scaleX(1);
}

.caret {
  width: 6px;
  height: 6px;
  margin-left: 6px;
  border-right: 1.5px solid currentColor;
  border-bottom: 1.5px solid currentColor;
  transform: rotate(45deg) translateY(-2px);
}

.nav-group {
  position: relative;
}

.nav-dropdown {
  display: none;
  position: absolute;
  top: 64px;
  left: 50%;
  width: 290px;
  padding: 10px;
  transform: translateX(-50%);
  background: #fff;
  border: 1px solid var(--portal-border);
  border-radius: 12px;
  box-shadow: var(--portal-shadow);
}

.nav-group:hover .nav-dropdown {
  display: grid;
  gap: 2px;
}

.dropdown-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 8px;
}

.dropdown-item:hover {
  background: #eef4ff;
}

.dropdown-icon {
  width: 36px;
  height: 36px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 8px;
  font-size: 20px;
  color: var(--c-primary);
  background: #eaf1ff;
}

.dropdown-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.dropdown-text b {
  font-size: 14px;
  color: var(--portal-text);
}

.dropdown-text small {
  font-size: 12px;
  color: var(--portal-text-3);
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
}

.user-avatar {
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  font-size: 13px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, var(--c-primary), var(--c-primary-deep));
}

.user-name {
  max-width: 110px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 14px;
}

.menu-toggle {
  display: none;
  border: none;
  background: none;
  font-size: 22px;
  color: var(--portal-text);
  cursor: pointer;
}

@media (max-width: 1260px) {
  .nav-link {
    padding: 0 8px;
    font-size: 14px;
  }

  .nav-link::after {
    left: 8px;
    right: 8px;
  }
}

@media (max-width: 1140px) {
  .header-inner {
    justify-content: space-between;
  }

  .nav {
    display: none;
    position: absolute;
    top: 75px;
    left: 0;
    right: 0;
    flex-direction: column;
    align-items: stretch;
    max-height: calc(100vh - 75px);
    overflow: auto;
    padding: 8px 16px 16px;
    background: #fff;
    border-bottom: 1px solid var(--portal-border);
  }

  .nav.open {
    display: flex;
  }

  .nav-link {
    width: 100%;
    height: 46px;
    padding: 0 8px;
    justify-content: space-between;
  }

  .nav-link::after {
    display: none;
  }

  .nav-dropdown,
  .nav-group:hover .nav-dropdown {
    display: none;
    position: static;
    width: auto;
    transform: none;
    padding: 0 0 8px 8px;
    border: none;
    box-shadow: none;
  }

  .nav-group.expanded .nav-dropdown {
    display: grid;
  }

  .menu-toggle {
    display: block;
  }
}

@media (max-width: 600px) {
  .brand-text {
    display: none;
  }

  .brand-logo {
    height: 42px;
  }
}
</style>

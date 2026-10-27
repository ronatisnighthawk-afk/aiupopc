<template>
  <header class="p-header" @keydown.esc="menuOpen = false">
    <div class="container p-header-inner">
      <router-link to="/" class="p-brand" @click="menuOpen = false">
        <img src="/brand-symbol.svg" class="p-brand-logo" :alt="site.name" />
        <b><i>AI</i>up<span>OPC</span></b>
        <span class="p-brand-tag">AI 平台</span>
      </router-link>

      <nav id="platform-nav" class="p-nav" :class="{ open: menuOpen }" aria-label="主导航">
        <router-link
          v-for="item in navItems"
          :key="item.path"
          :to="item.path"
          class="p-nav-link"
          :class="{ active: isActive(item.path) }"
          @click="menuOpen = false"
        >
          {{ item.label }}
        </router-link>
      </nav>

      <div class="p-actions">
        <router-link
          v-if="userState.token"
          :to="{ path: '/user', query: { tab: 'messages' } }"
          class="p-bell"
          :aria-label="unreadCount > 0 ? `消息，${unreadCount} 条未读` : '消息'"
        >
          <XaIcon name="bell" />
          <em v-if="unreadCount > 0" class="p-bell-badge">{{ unreadCount > 99 ? '99+' : unreadCount }}</em>
        </router-link>
        <el-dropdown v-if="userState.token" trigger="click" @command="onCommand">
          <span class="p-user">
            <span class="p-avatar">{{ initialOf(userState.nickName || userState.userName || 'U') }}</span>
            <span class="p-user-name">{{ userState.nickName || userState.userName || '我的账号' }}</span>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="wallet">钱包与券</el-dropdown-item>
              <el-dropdown-item command="dev">Token 与 API</el-dropdown-item>
              <el-dropdown-item command="works">我的作品</el-dropdown-item>
              <el-dropdown-item command="apply">我的申请</el-dropdown-item>
              <el-dropdown-item command="messages">消息{{ unreadCount > 0 ? `（${unreadCount} 条未读）` : '' }}</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <template v-else>
          <el-button text @click="router.push({ path: '/login', query: { redirect: route.fullPath } })">登录</el-button>
          <el-button type="primary" @click="router.push('/register')">免费注册</el-button>
        </template>
        <button
          class="p-menu-toggle"
          type="button"
          :aria-label="menuOpen ? '关闭菜单' : '打开菜单'"
          :aria-expanded="menuOpen"
          aria-controls="platform-nav"
          @click="menuOpen = !menuOpen"
        >
          <span aria-hidden="true"></span>
        </button>
      </div>
    </div>
  </header>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus';
import { onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import XaIcon from '@/components/XaIcon.vue';
import { site } from '@/config/site';
import { logout, userState } from '@/store/user';
import { initialOf } from '@/utils/format';
import { refreshUnread, unreadCount } from '../unread';

const route = useRoute();
const router = useRouter();
const menuOpen = ref(false);

const navItems = [
  { path: '/', label: '首页' },
  { path: '/office', label: 'AI 办公' },
  { path: '/models', label: 'Token 超市' },
  { path: '/compute', label: '算力超市' },
  { path: '/agents', label: '智能体' },
  // AIGC 创作台在单独的地址，经 /sso 单点登录进入（没配地址时不显示）
  ...(site.studioUrl ? [{ path: '/sso?target=studio', label: 'AIGC 创作' }] : []),
  { path: '/contact', label: '企业采购' }
];

const isActive = (path: string) => (path === '/' ? route.path === '/' : route.path.startsWith(path));

watch(() => route.fullPath, () => (menuOpen.value = false));

// 未读数：换页面、登录状态变化、回到这个标签页时刷新，停在页面上每 2 分钟刷新一次
watch(() => [route.path, userState.token], () => refreshUnread());
const onVisible = () => {
  if (document.visibilityState === 'visible') {
    refreshUnread();
  }
};
let timer: number | undefined;
onMounted(() => {
  refreshUnread();
  document.addEventListener('visibilitychange', onVisible);
  timer = window.setInterval(onVisible, 120000);
});
onBeforeUnmount(() => {
  document.removeEventListener('visibilitychange', onVisible);
  window.clearInterval(timer);
});

const onCommand = async (command: string) => {
  if (command === 'logout') {
    await logout();
    ElMessage.success('已退出登录');
    router.push('/');
    return;
  }
  router.push({ path: '/user', query: { tab: command } });
};
</script>

<style scoped>
.p-header {
  position: sticky;
  top: 0;
  z-index: 50;
  background: rgba(255, 255, 255, 0.96);
  border-bottom: 1px solid var(--portal-border);
  backdrop-filter: blur(8px);
}

.p-header-inner {
  height: 68px;
  display: flex;
  align-items: center;
  gap: 24px;
}

.p-brand {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--portal-text);
  flex-shrink: 0;
}

.p-brand-logo {
  width: 30px;
  height: 30px;
}

.p-brand b {
  font-size: 19px;
  letter-spacing: -0.3px;
}

.p-brand b i {
  font-style: normal;
  color: var(--primary);
}

.p-brand b span {
  font-weight: 500;
}

.p-brand-tag {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 999px;
  background: var(--primary-soft);
  color: var(--primary);
  white-space: nowrap;
}

.p-nav {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 4px;
  min-width: 0;
}

.p-nav-link {
  padding: 8px 12px;
  border-radius: 8px;
  font-size: 15px;
  color: var(--portal-text-2);
  white-space: nowrap;
}

.p-nav-link:hover,
.p-nav-link.active {
  color: var(--primary);
  background: var(--primary-soft);
}

.p-actions {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}

.p-bell {
  position: relative;
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  border-radius: 8px;
  color: var(--portal-text-2);
}

.p-bell:hover {
  color: var(--primary);
  background: var(--primary-soft);
}

.p-bell .xa-icon {
  width: 22px;
  height: 22px;
}

.p-bell-badge {
  position: absolute;
  top: 3px;
  right: 1px;
  min-width: 18px;
  padding: 0 5px;
  border-radius: 9px;
  font-size: 11px;
  font-style: normal;
  line-height: 18px;
  text-align: center;
  color: #fff;
  background: var(--el-color-danger, #f56c6c);
}

.p-user {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.p-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--primary);
  color: #fff;
  font-weight: 600;
}

.p-user-name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 14px;
}

.p-menu-toggle {
  display: none;
  width: 40px;
  height: 40px;
  border: 1px solid var(--portal-border);
  border-radius: 8px;
  background: #fff;
  cursor: pointer;
  position: relative;
}

.p-menu-toggle span,
.p-menu-toggle span::before,
.p-menu-toggle span::after {
  position: absolute;
  left: 11px;
  width: 16px;
  height: 2px;
  background: var(--portal-text);
  content: '';
}

.p-menu-toggle span {
  top: 19px;
}

.p-menu-toggle span::before {
  top: -6px;
  left: 0;
}

.p-menu-toggle span::after {
  top: 6px;
  left: 0;
}

/* 七个导航项：窄于 1100px 收进菜单按钮 */
@media (max-width: 1100px) {
  .p-header-inner {
    gap: 12px;
  }

  .p-menu-toggle {
    display: block;
  }

  .p-nav {
    display: none;
    position: absolute;
    top: 68px;
    left: 0;
    right: 0;
    flex-direction: column;
    align-items: stretch;
    padding: 8px 16px 16px;
    background: #fff;
    border-bottom: 1px solid var(--portal-border);
    box-shadow: var(--portal-shadow);
  }

  .p-nav.open {
    display: flex;
  }

  .p-nav-link {
    padding: 12px;
  }

  .p-user-name {
    display: none;
  }

  .p-actions {
    margin-left: auto;
  }
}

@media (max-width: 420px) {
  .p-brand-tag {
    display: none;
  }

  .p-actions .el-button {
    padding: 8px 10px;
  }
}
</style>

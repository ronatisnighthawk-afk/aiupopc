<template>
  <a v-if="show" :href="url" target="_blank" rel="noopener" class="msg-bell" :aria-label="count > 0 ? `消息，${count} 条未读` : '消息'" title="消息（在 AI 平台「我的」查看）">
    <XaIcon name="bell" />
    <em v-if="count > 0" class="msg-bell-badge">{{ count > 99 ? '99+' : count }}</em>
  </a>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { site } from '@/config/site';
import { userState } from '@/store/user';
import { request } from '@/utils/request';
import XaIcon from './XaIcon.vue';

/** 统一认证下消息都在账号中心（公共 AI 平台）「我的 → 消息」：门户顶栏只显示未读数，点开跳过去 */
const route = useRoute();
const show = computed(() => !!userState.token && !!site.authCentralUrl);
const url = computed(() => `${site.authCentralUrl}/user?tab=messages`);
const count = ref(0);

const refresh = async () => {
  if (!show.value) {
    count.value = 0;
    return;
  }
  try {
    const res = await request<{ count: number }>({ url: '/portal/user/message/unread', method: 'get', silent: true });
    count.value = Number(res.data?.count || 0);
  } catch {
    // 取不到时保留上一次的数字
  }
};

// 换页面、登录状态变化、回到这个标签页时刷新（在 AI 平台看完消息回来就对上了），停在页面上每 2 分钟刷新一次
watch(() => [route.path, userState.token], refresh);
const onVisible = () => {
  if (document.visibilityState === 'visible') {
    refresh();
  }
};
let timer: number | undefined;
onMounted(() => {
  refresh();
  document.addEventListener('visibilitychange', onVisible);
  timer = window.setInterval(onVisible, 120000);
});
onBeforeUnmount(() => {
  document.removeEventListener('visibilitychange', onVisible);
  window.clearInterval(timer);
});
</script>

<style scoped>
.msg-bell { position: relative; display: grid; place-items: center; width: 40px; height: 40px; flex-shrink: 0; border-radius: 8px; color: var(--portal-text-2); }
.msg-bell:hover { color: var(--primary); background: var(--primary-soft); }
.msg-bell .xa-icon { width: 22px; height: 22px; }
.msg-bell-badge { position: absolute; top: 3px; right: 1px; min-width: 18px; padding: 0 5px; border-radius: 9px; font-size: 11px; font-style: normal; line-height: 18px; text-align: center; color: #fff; background: var(--el-color-danger, #f56c6c); }
</style>

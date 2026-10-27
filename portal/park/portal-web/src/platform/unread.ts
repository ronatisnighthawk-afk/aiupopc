import { ref } from 'vue';
import { userState } from '@/store/user';
import { getUnreadCount } from './api';

/** 未读消息数：顶栏铃铛和「我的 → 消息」共用，标了已读就跟着变 */
export const unreadCount = ref(0);

let loading: Promise<void> | null = null;

export function refreshUnread(): Promise<void> {
  if (!userState.token) {
    unreadCount.value = 0;
    return Promise.resolve();
  }
  if (!loading) {
    loading = getUnreadCount()
      .then(res => {
        unreadCount.value = Number(res.data?.count || 0);
      })
      .catch(() => {
        // 取不到时保留上一次的数字
      })
      .finally(() => {
        loading = null;
      });
  }
  return loading;
}

import { ElMessage } from 'element-plus';
import { useRoute, useRouter } from 'vue-router';
import { isLoggedIn } from '@/store/user';

/** 需要登录的操作：未登录时提示并跳转登录页，登录后回到当前页面 */
export function useLoginGate() {
  const router = useRouter();
  const route = useRoute();

  return (message = '请先登录') => {
    if (isLoggedIn()) {
      return true;
    }
    ElMessage.warning(message);
    router.push({ path: '/login', query: { redirect: route.fullPath } });
    return false;
  };
}

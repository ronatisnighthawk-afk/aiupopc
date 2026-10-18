import { ElMessage } from 'element-plus';
import { ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import type { ComputeItem } from '@/api/portal';
import { isLoggedIn } from '@/store/user';

/** 算力申请弹窗：未登录时先跳转登录 */
export function useComputeApply() {
  const router = useRouter();
  const route = useRoute();
  const applyVisible = ref(false);
  const applyTarget = ref<ComputeItem | null>(null);

  const openApply = (item: ComputeItem) => {
    if (!isLoggedIn()) {
      ElMessage.warning('请先登录后再申请');
      router.push({ path: '/login', query: { redirect: route.fullPath } });
      return;
    }
    applyTarget.value = item;
    applyVisible.value = true;
  };

  return { applyVisible, applyTarget, openApply };
}

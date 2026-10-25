import { ref } from 'vue';
import type { OfficeProduct } from '@/api/office';
import { useLoginGate } from '@/composables/useLoginGate';

/** AI 办公咨询弹窗：未登录时先跳转登录，登录后回到当前页面 */
export function useOfficeLead() {
  const requireLogin = useLoginGate();
  const leadVisible = ref(false);
  const leadTarget = ref<OfficeProduct | null>(null);
  const leadType = ref('1');

  const openLead = (product: OfficeProduct, type: string) => {
    if (!requireLogin('请先登录后再提交咨询')) {
      return;
    }
    leadTarget.value = product;
    leadType.value = type;
    leadVisible.value = true;
  };

  return { leadVisible, leadTarget, leadType, openLead };
}

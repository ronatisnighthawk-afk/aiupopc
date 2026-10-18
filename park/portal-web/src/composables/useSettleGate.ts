import { ElMessageBox } from 'element-plus';
import { useRouter } from 'vue-router';
import { getMySettle } from '@/api/portal';

/**
 * 需要入驻 OPC 才能做的操作（承接需求、领取券额度）：已入驻放行，否则引导去入驻页。
 * 调用前应先确认已登录。
 */
export function useSettleGate() {
  const router = useRouter();

  return async (action = '承接需求') => {
    const res = await getMySettle().catch(() => null);
    const status = res?.data?.status;
    if (status === '1') {
      return true;
    }
    const pending = status === '0';
    try {
      await ElMessageBox.confirm(
        pending
          ? `你的入驻申请还在审核中，通过后就能${action}。`
          : `${action}需要先入驻社区。在线填写入驻申请，1—3 个工作日完成审核。`,
        '需要先入驻',
        { confirmButtonText: pending ? '查看进度' : '去入驻', cancelButtonText: '稍后再说', type: 'info' }
      );
      router.push(pending ? '/user?tab=settle' : '/settle');
    } catch {
      // 用户选了稍后再说
    }
    return false;
  };
}

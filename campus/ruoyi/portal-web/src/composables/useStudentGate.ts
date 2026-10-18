import { ElMessageBox } from 'element-plus';
import { useRouter } from 'vue-router';
import { getMyStudentAuth } from '@/api/portal';

/**
 * 需要学生认证的操作（报名任务、参赛）：已认证放行，否则引导去认证页。
 * 调用前应先确认已登录。
 */
export function useStudentGate() {
  const router = useRouter();

  return async (action = '报名任务') => {
    const res = await getMyStudentAuth().catch(() => null);
    const status = res?.data?.status;
    if (status === '1') {
      return true;
    }
    const pending = status === '0';
    try {
      await ElMessageBox.confirm(
        pending
          ? `你的学生认证还在审核中，通过后就能${action}。`
          : `${action}需要先完成学生认证，只要填一个学信网在线验证码，1—2 个工作日审核。`,
        '需要学生认证',
        { confirmButtonText: pending ? '查看进度' : '去认证', cancelButtonText: '稍后再说', type: 'info' }
      );
      router.push('/student-verify');
    } catch {
      // 用户选了稍后再说
    }
    return false;
  };
}

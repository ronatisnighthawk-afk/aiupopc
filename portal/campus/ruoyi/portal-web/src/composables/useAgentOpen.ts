import { ElMessage } from 'element-plus';
import { useRouter } from 'vue-router';
import type { AgentItem } from '@/api/portal';
import { isLoggedIn } from '@/store/user';

/** 打开智能体：未配置地址提示即将上线；需要登录时先去登录；按打开方式内嵌或新窗口 */
export function useAgentOpen() {
  const router = useRouter();
  return (agent: AgentItem) => {
    if (!agent.appUrl) {
      ElMessage.info('该智能体即将上线，敬请期待');
      return;
    }
    const target = `/agents/${agent.agentId}`;
    if (agent.needLogin === 'Y' && !isLoggedIn()) {
      ElMessage.warning('请先登录后体验');
      router.push({ path: '/login', query: { redirect: target } });
      return;
    }
    if (agent.openMode === '2') {
      window.open(agent.appUrl, '_blank', 'noopener');
      return;
    }
    router.push(target);
  };
}

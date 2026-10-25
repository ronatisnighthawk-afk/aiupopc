import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { PortalCockpitVO, PortalStatsVO } from './types';

// 运营总览：待办事项与内容概览
export function getPortalStats(): AxiosPromise<PortalStatsVO> {
  return request({
    url: '/portal/stats/overview',
    method: 'get'
  });
}

// 运营监测驾驶舱
export function getCockpit(): AxiosPromise<PortalCockpitVO> {
  return request({
    url: '/portal/stats/cockpit',
    method: 'get'
  });
}

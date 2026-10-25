import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { PortalAgentForm, PortalAgentQuery, PortalAgentVO } from './types';

// 查询智能体列表
export function listPortalAgent(query: PortalAgentQuery): AxiosPromise<PageResult<PortalAgentVO>> {
  return request({
    url: '/portal/agent/list',
    method: 'get',
    params: query
  });
}

// 查询智能体详情
export function getPortalAgent(agentId: string | number): AxiosPromise<PortalAgentVO> {
  return request({
    url: '/portal/agent/' + agentId,
    method: 'get'
  });
}

// 新增智能体
export function addPortalAgent(data: PortalAgentForm) {
  return request({
    url: '/portal/agent',
    method: 'post',
    data: data
  });
}

// 修改智能体
export function updatePortalAgent(data: PortalAgentForm) {
  return request({
    url: '/portal/agent',
    method: 'put',
    data: data
  });
}

// 删除智能体
export function delPortalAgent(agentId: string | number | Array<string | number>) {
  return request({
    url: '/portal/agent/' + agentId,
    method: 'delete'
  });
}

import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { PortalCooperationApplyAuditForm, PortalCooperationApplyQuery, PortalCooperationApplyVO } from './types';

// 查询合作申请列表
export function listPortalCooperationApply(
  query: PortalCooperationApplyQuery
): AxiosPromise<PageResult<PortalCooperationApplyVO>> {
  return request({
    url: '/portal/cooperationApply/list',
    method: 'get',
    params: query
  });
}

// 查询合作申请详情
export function getPortalCooperationApply(applyId: string | number): AxiosPromise<PortalCooperationApplyVO> {
  return request({
    url: '/portal/cooperationApply/' + applyId,
    method: 'get'
  });
}

// 处理合作申请
export function auditPortalCooperationApply(data: PortalCooperationApplyAuditForm) {
  return request({
    url: '/portal/cooperationApply/audit',
    method: 'put',
    data: data
  });
}

// 删除合作申请
export function delPortalCooperationApply(applyId: string | number | Array<string | number>) {
  return request({
    url: '/portal/cooperationApply/' + applyId,
    method: 'delete'
  });
}

import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { PortalJobApplyAuditForm, PortalJobApplyQuery, PortalJobApplyVO } from './types';

// 查询岗位投递列表
export function listPortalJobApply(query: PortalJobApplyQuery): AxiosPromise<PageResult<PortalJobApplyVO>> {
  return request({
    url: '/portal/jobApply/list',
    method: 'get',
    params: query
  });
}

// 查询岗位投递详情
export function getPortalJobApply(applyId: string | number): AxiosPromise<PortalJobApplyVO> {
  return request({
    url: '/portal/jobApply/' + applyId,
    method: 'get'
  });
}

// 处理岗位投递
export function auditPortalJobApply(data: PortalJobApplyAuditForm) {
  return request({
    url: '/portal/jobApply/audit',
    method: 'put',
    data: data
  });
}

// 删除岗位投递
export function delPortalJobApply(applyId: string | number | Array<string | number>) {
  return request({
    url: '/portal/jobApply/' + applyId,
    method: 'delete'
  });
}

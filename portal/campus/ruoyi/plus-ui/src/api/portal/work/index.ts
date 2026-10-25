import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { PortalWorkAuditForm, PortalWorkQuery, PortalWorkVO } from './types';

// 查询作品列表
export function listPortalWork(query: PortalWorkQuery): AxiosPromise<PageResult<PortalWorkVO>> {
  return request({
    url: '/portal/work/list',
    method: 'get',
    params: query
  });
}

// 查询作品详情
export function getPortalWork(workId: string | number): AxiosPromise<PortalWorkVO> {
  return request({
    url: '/portal/work/' + workId,
    method: 'get'
  });
}

// 审核作品：通过、驳回或下架
export function auditPortalWork(data: PortalWorkAuditForm) {
  return request({
    url: '/portal/work/audit',
    method: 'put',
    data: data
  });
}

// 删除作品
export function delPortalWork(workId: string | number | Array<string | number>) {
  return request({
    url: '/portal/work/' + workId,
    method: 'delete'
  });
}

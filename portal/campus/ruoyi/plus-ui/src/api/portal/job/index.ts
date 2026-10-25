import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { PortalJobAuditForm, PortalJobForm, PortalJobQuery, PortalJobVO } from './types';

// 查询岗位列表
export function listPortalJob(query: PortalJobQuery): AxiosPromise<PageResult<PortalJobVO>> {
  return request({
    url: '/portal/job/list',
    method: 'get',
    params: query
  });
}

// 查询岗位详情
export function getPortalJob(jobId: string | number): AxiosPromise<PortalJobVO> {
  return request({
    url: '/portal/job/' + jobId,
    method: 'get'
  });
}

// 新增岗位
export function addPortalJob(data: PortalJobForm) {
  return request({
    url: '/portal/job',
    method: 'post',
    data: data
  });
}

// 修改岗位
export function updatePortalJob(data: PortalJobForm) {
  return request({
    url: '/portal/job',
    method: 'put',
    data: data
  });
}

// 删除岗位
export function delPortalJob(jobId: string | number | Array<string | number>) {
  return request({
    url: '/portal/job/' + jobId,
    method: 'delete'
  });
}

// 审核门户用户发布的任务，通过后自动上架
export function auditPortalJob(data: PortalJobAuditForm) {
  return request({
    url: '/portal/job/audit',
    method: 'put',
    data: data
  });
}

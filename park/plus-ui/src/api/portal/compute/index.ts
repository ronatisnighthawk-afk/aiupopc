import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { PortalComputeForm, PortalComputeQuery, PortalComputeVO } from './types';

// 查询算力资源列表
export function listPortalCompute(query: PortalComputeQuery): AxiosPromise<PageResult<PortalComputeVO>> {
  return request({
    url: '/portal/compute/list',
    method: 'get',
    params: query
  });
}

// 查询算力资源详情
export function getPortalCompute(computeId: string | number): AxiosPromise<PortalComputeVO> {
  return request({
    url: '/portal/compute/' + computeId,
    method: 'get'
  });
}

// 新增算力资源
export function addPortalCompute(data: PortalComputeForm) {
  return request({
    url: '/portal/compute',
    method: 'post',
    data: data
  });
}

// 修改算力资源
export function updatePortalCompute(data: PortalComputeForm) {
  return request({
    url: '/portal/compute',
    method: 'put',
    data: data
  });
}

// 删除算力资源
export function delPortalCompute(computeId: string | number | Array<string | number>) {
  return request({
    url: '/portal/compute/' + computeId,
    method: 'delete'
  });
}

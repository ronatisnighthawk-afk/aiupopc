import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { PortalModelForm, PortalModelQuery, PortalModelVO } from './types';

// 查询模型列表
export function listPortalModel(query: PortalModelQuery): AxiosPromise<PageResult<PortalModelVO>> {
  return request({
    url: '/portal/model/list',
    method: 'get',
    params: query
  });
}

// 查询模型详情
export function getPortalModel(modelId: string | number): AxiosPromise<PortalModelVO> {
  return request({
    url: '/portal/model/' + modelId,
    method: 'get'
  });
}

// 新增模型
export function addPortalModel(data: PortalModelForm) {
  return request({
    url: '/portal/model',
    method: 'post',
    data: data
  });
}

// 修改模型
export function updatePortalModel(data: PortalModelForm) {
  return request({
    url: '/portal/model',
    method: 'put',
    data: data
  });
}

// 删除模型
export function delPortalModel(modelId: string | number | Array<string | number>) {
  return request({
    url: '/portal/model/' + modelId,
    method: 'delete'
  });
}

// 从 new-api 同步模型
export function syncPortalModelFromNewApi() {
  return request({
    url: '/portal/model/syncNewApi',
    method: 'post',
    timeout: 120000
  });
}

import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { PortalOfficeProductForm, PortalOfficeProductQuery, PortalOfficeProductVO } from './types';

// 查询 AI 办公产品列表
export function listPortalOfficeProduct(query: PortalOfficeProductQuery): AxiosPromise<PageResult<PortalOfficeProductVO>> {
  return request({
    url: '/portal/officeProduct/list',
    method: 'get',
    params: query
  });
}

// 查询产品详情
export function getPortalOfficeProduct(productId: string | number): AxiosPromise<PortalOfficeProductVO> {
  return request({
    url: '/portal/officeProduct/' + productId,
    method: 'get'
  });
}

// 新增产品
export function addPortalOfficeProduct(data: PortalOfficeProductForm) {
  return request({
    url: '/portal/officeProduct',
    method: 'post',
    data: data
  });
}

// 修改产品
export function updatePortalOfficeProduct(data: PortalOfficeProductForm) {
  return request({
    url: '/portal/officeProduct',
    method: 'put',
    data: data
  });
}

// 删除产品
export function delPortalOfficeProduct(productId: string | number | Array<string | number>) {
  return request({
    url: '/portal/officeProduct/' + productId,
    method: 'delete'
  });
}

import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { PortalRedeemCodeGenerateForm, PortalRedeemCodeQuery, PortalRedeemCodeVO } from './types';

// 查询兑换码列表
export function listPortalRedeemCode(query: PortalRedeemCodeQuery): AxiosPromise<PageResult<PortalRedeemCodeVO>> {
  return request({
    url: '/portal/redeemCode/list',
    method: 'get',
    params: query
  });
}

// 批量生成兑换码，返回生成的兑换码
export function generatePortalRedeemCode(data: PortalRedeemCodeGenerateForm): AxiosPromise<string[]> {
  return request({
    url: '/portal/redeemCode/generate',
    method: 'post',
    data: data
  });
}

// 作废兑换码
export function voidPortalRedeemCode(codeIds: string | number | Array<string | number>) {
  return request({
    url: '/portal/redeemCode/void/' + codeIds,
    method: 'put'
  });
}

// 删除兑换码
export function delPortalRedeemCode(codeIds: string | number | Array<string | number>) {
  return request({
    url: '/portal/redeemCode/' + codeIds,
    method: 'delete'
  });
}

// 按批次导出全部状态的兑换码 CSV（响应拦截器对 blob 直接返回文件体）
export function exportPortalRedeemCode(batchNo: string): Promise<Blob> {
  return request({
    url: '/portal/redeemCode/export',
    method: 'get',
    params: { batchNo },
    responseType: 'blob'
  }) as Promise<Blob>;
}

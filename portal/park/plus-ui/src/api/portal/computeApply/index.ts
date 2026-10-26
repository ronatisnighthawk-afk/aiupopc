import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { VoucherVO } from '../wallet/types';
import type { PortalComputeApplyAuditForm, PortalComputeApplyQuery, PortalComputeApplyVO } from './types';

// 查询算力申请列表
export function listPortalComputeApply(query: PortalComputeApplyQuery): AxiosPromise<PageResult<PortalComputeApplyVO>> {
  return request({
    url: '/portal/computeApply/list',
    method: 'get',
    params: query
  });
}

// 查询算力申请详情
export function getPortalComputeApply(applyId: string | number): AxiosPromise<PortalComputeApplyVO> {
  return request({
    url: '/portal/computeApply/' + applyId,
    method: 'get'
  });
}

// 申请人现在可用的算力券（审核通过时可以选择抵扣）
export function listComputeApplyVouchers(applyId: string | number): AxiosPromise<VoucherVO[]> {
  return request({
    url: '/portal/computeApply/' + applyId + '/vouchers',
    method: 'get'
  });
}

// 审核算力申请
export function auditPortalComputeApply(data: PortalComputeApplyAuditForm) {
  return request({
    url: '/portal/computeApply/audit',
    method: 'put',
    data: data
  });
}

// 删除算力申请
export function delPortalComputeApply(applyId: string | number | Array<string | number>) {
  return request({
    url: '/portal/computeApply/' + applyId,
    method: 'delete'
  });
}

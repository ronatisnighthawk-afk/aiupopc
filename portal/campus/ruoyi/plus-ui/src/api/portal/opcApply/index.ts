import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { PortalOpcApplyAuditForm, PortalOpcApplyQuery, PortalOpcApplyVO } from './types';

// 查询 OPC 入驻申请列表
export function listPortalOpcApply(query: PortalOpcApplyQuery): AxiosPromise<PageResult<PortalOpcApplyVO>> {
  return request({
    url: '/portal/opcApply/list',
    method: 'get',
    params: query
  });
}

// 查询 OPC 入驻申请详情
export function getPortalOpcApply(applyId: string | number): AxiosPromise<PortalOpcApplyVO> {
  return request({
    url: '/portal/opcApply/' + applyId,
    method: 'get'
  });
}

// 审核 OPC 入驻申请
export function auditPortalOpcApply(data: PortalOpcApplyAuditForm) {
  return request({
    url: '/portal/opcApply/audit',
    method: 'put',
    data: data
  });
}

// 删除 OPC 入驻申请
export function delPortalOpcApply(applyId: string | number | Array<string | number>) {
  return request({
    url: '/portal/opcApply/' + applyId,
    method: 'delete'
  });
}

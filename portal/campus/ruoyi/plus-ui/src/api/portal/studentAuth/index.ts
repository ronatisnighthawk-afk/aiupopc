import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { PortalStudentAuthAuditForm, PortalStudentAuthQuery, PortalStudentAuthVO } from './types';

// 查询学生认证列表
export function listPortalStudentAuth(query: PortalStudentAuthQuery): AxiosPromise<PageResult<PortalStudentAuthVO>> {
  return request({
    url: '/portal/studentAuth/list',
    method: 'get',
    params: query
  });
}

// 查询学生认证详情
export function getPortalStudentAuth(authId: string | number): AxiosPromise<PortalStudentAuthVO> {
  return request({
    url: '/portal/studentAuth/' + authId,
    method: 'get'
  });
}

// 审核学生认证
export function auditPortalStudentAuth(data: PortalStudentAuthAuditForm) {
  return request({
    url: '/portal/studentAuth/audit',
    method: 'put',
    data: data
  });
}

// 删除学生认证
export function delPortalStudentAuth(authId: string | number | Array<string | number>) {
  return request({
    url: '/portal/studentAuth/' + authId,
    method: 'delete'
  });
}

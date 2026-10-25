import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { PortalOfficeLeadFollowForm, PortalOfficeLeadQuery, PortalOfficeLeadVO } from './types';

// 查询咨询线索列表
export function listPortalOfficeLead(query: PortalOfficeLeadQuery): AxiosPromise<PageResult<PortalOfficeLeadVO>> {
  return request({
    url: '/portal/officeLead/list',
    method: 'get',
    params: query
  });
}

// 查询线索详情
export function getPortalOfficeLead(leadId: string | number): AxiosPromise<PortalOfficeLeadVO> {
  return request({
    url: '/portal/officeLead/' + leadId,
    method: 'get'
  });
}

// 跟进线索
export function followPortalOfficeLead(data: PortalOfficeLeadFollowForm) {
  return request({
    url: '/portal/officeLead/follow',
    method: 'put',
    data: data
  });
}

// 删除线索
export function delPortalOfficeLead(leadId: string | number | Array<string | number>) {
  return request({
    url: '/portal/officeLead/' + leadId,
    method: 'delete'
  });
}

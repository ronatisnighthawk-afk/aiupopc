import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { PortalPromoChannelForm, PortalPromoChannelQuery, PortalPromoChannelVO } from './types';

// 查询推广渠道列表（带效果统计）
export function listPortalPromoChannel(query: PortalPromoChannelQuery): AxiosPromise<PageResult<PortalPromoChannelVO>> {
  return request({
    url: '/portal/promoChannel/list',
    method: 'get',
    params: query
  });
}

// 查询渠道详情
export function getPortalPromoChannel(channelId: string | number): AxiosPromise<PortalPromoChannelVO> {
  return request({
    url: '/portal/promoChannel/' + channelId,
    method: 'get'
  });
}

// 新增渠道
export function addPortalPromoChannel(data: PortalPromoChannelForm) {
  return request({
    url: '/portal/promoChannel',
    method: 'post',
    data: data
  });
}

// 修改渠道
export function updatePortalPromoChannel(data: PortalPromoChannelForm) {
  return request({
    url: '/portal/promoChannel',
    method: 'put',
    data: data
  });
}

// 删除渠道
export function delPortalPromoChannel(channelId: string | number | Array<string | number>) {
  return request({
    url: '/portal/promoChannel/' + channelId,
    method: 'delete'
  });
}

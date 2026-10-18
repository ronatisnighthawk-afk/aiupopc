import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { PortalNewsForm, PortalNewsQuery, PortalNewsVO } from './types';

// 查询资讯列表
export function listPortalNews(query: PortalNewsQuery): AxiosPromise<PageResult<PortalNewsVO>> {
  return request({
    url: '/portal/news/list',
    method: 'get',
    params: query
  });
}

// 查询资讯详情
export function getPortalNews(newsId: string | number): AxiosPromise<PortalNewsVO> {
  return request({
    url: '/portal/news/' + newsId,
    method: 'get'
  });
}

// 新增资讯
export function addPortalNews(data: PortalNewsForm) {
  return request({
    url: '/portal/news',
    method: 'post',
    data: data
  });
}

// 修改资讯
export function updatePortalNews(data: PortalNewsForm) {
  return request({
    url: '/portal/news',
    method: 'put',
    data: data
  });
}

// 删除资讯
export function delPortalNews(newsId: string | number | Array<string | number>) {
  return request({
    url: '/portal/news/' + newsId,
    method: 'delete'
  });
}

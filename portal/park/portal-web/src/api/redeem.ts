import { type PageResult, request } from '@/utils/request';

export interface RedeemResult {
  /** 面值（元） */
  amount: number;
  /** 兑换后的余额（元） */
  balance?: number;
}

export interface RedeemRecord {
  codeId: string;
  code: string;
  amount: number;
  usedTime: string;
}

export const redeemCode = (code: string) => request<RedeemResult>({ url: '/portal/user/redeem', method: 'post', data: { code } });

export const listMyRedeems = (params: { pageNum: number; pageSize: number }) =>
  request<PageResult<RedeemRecord>>({ url: '/portal/user/redeem/list', method: 'get', params });

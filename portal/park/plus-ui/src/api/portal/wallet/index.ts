import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type {
  ApplyCenterQuery,
  ApplyCenterVO,
  VoucherBatchForm,
  VoucherBatchPreview,
  VoucherBatchVO,
  VoucherQuery,
  VoucherReportRow,
  VoucherRuleForm,
  VoucherRuleVO,
  VoucherVO
} from './types';

// ---------------------------------------------------------------- 券种与规则

export function listVoucherRule(query: PageQuery): AxiosPromise<PageResult<VoucherRuleVO>> {
  return request({ url: '/portal/voucherRule/list', method: 'get', params: query });
}

export function voucherRuleOptions(): AxiosPromise<VoucherRuleVO[]> {
  return request({ url: '/portal/voucherRule/options', method: 'get' });
}

export function addVoucherRule(data: VoucherRuleForm) {
  return request({ url: '/portal/voucherRule', method: 'post', data });
}

export function updateVoucherRule(data: VoucherRuleForm) {
  return request({ url: '/portal/voucherRule', method: 'put', data });
}

// 开启（0）/ 关闭（1）自动发放
export function changeVoucherRuleStatus(ruleId: string | number, status: string) {
  return request({ url: '/portal/voucherRule/status', method: 'put', data: { ruleId, status } });
}

export function delVoucherRule(ruleIds: string | number | Array<string | number>) {
  return request({ url: '/portal/voucherRule/' + ruleIds, method: 'delete' });
}

// ---------------------------------------------------------------- 券记录

export function listVoucher(query: VoucherQuery): AxiosPromise<PageResult<VoucherVO>> {
  return request({ url: '/portal/voucher/list', method: 'get', params: query });
}

export function voidVoucher(voucherId: string | number, reason: string): AxiosPromise<VoucherVO> {
  return request({ url: `/portal/voucher/${voucherId}/void`, method: 'put', data: { reason } });
}

// 立即执行一次记账与到期作废
export function runVoucherExpire(): AxiosPromise<Record<string, number>> {
  return request({ url: '/portal/voucher/expire/run', method: 'post' });
}

// ---------------------------------------------------------------- 批量发放

export function listVoucherBatch(query: PageQuery): AxiosPromise<PageResult<VoucherBatchVO>> {
  return request({ url: '/portal/voucherBatch/list', method: 'get', params: query });
}

export function previewVoucherBatch(data: VoucherBatchForm): AxiosPromise<VoucherBatchPreview> {
  return request({ url: '/portal/voucherBatch/preview', method: 'post', data });
}

export function confirmVoucherBatch(token: string): AxiosPromise<string> {
  return request({ url: '/portal/voucherBatch/confirm', method: 'post', data: { token } });
}

// ---------------------------------------------------------------- 券补报表

export function listVoucherReport(params: { startDate?: string; endDate?: string; edition?: string }): AxiosPromise<VoucherReportRow[]> {
  return request({ url: '/portal/voucherReport/list', method: 'get', params });
}

// ---------------------------------------------------------------- 申请中心

export function listApplyCenter(query: ApplyCenterQuery): AxiosPromise<PageResult<ApplyCenterVO>> {
  return request({ url: '/portal/applyCenter/list', method: 'get', params: query });
}

export function applyCenterCounts(): AxiosPromise<Record<string, Record<string, number>>> {
  return request({ url: '/portal/applyCenter/counts', method: 'get' });
}

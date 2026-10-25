import { type PageResult, request } from '@/utils/request';

/** AI 办公产品（门户不返回跳转地址本身，linkable 表示可以「了解产品」） */
export interface OfficeProduct {
  productId: string;
  name: string;
  vendor: string;
  category: string;
  slogan: string;
  description: string;
  highlights: string;
  scenarios: string;
  audience: string;
  priceNote: string;
  trialEnabled: string;
  tags: string;
  isRecommend: string;
  linkable: boolean;
}

/** 产品分类，与后台字典 portal_office_category 一致 */
export const officeCategories = [
  { value: '1', label: '综合办公' },
  { value: '2', label: '编程开发' },
  { value: '3', label: '电商运营' },
  { value: '4', label: '内容创作' },
  { value: '5', label: '行业应用' }
];

/** 线索状态，与后台字典 portal_office_lead_status 一致 */
export const officeLeadStatuses = [
  { value: '0', label: '已提交', type: 'info' },
  { value: '1', label: '跟进中', type: 'warning' },
  { value: '2', label: '已开通试用', type: 'primary' },
  { value: '3', label: '已成交', type: 'success' },
  { value: '4', label: '已关闭', type: 'info' }
] as const;

export interface OfficeLeadForm {
  productId: string;
  /** 1申请试用 2采购咨询 */
  leadType: string;
  companyName: string;
  contactName: string;
  contactPhone: string;
  seats?: number;
  message?: string;
  refCode?: string;
}

export interface OfficeLeadItem {
  leadId: string;
  productName: string;
  leadType: string;
  companyName: string;
  seats?: number;
  status: string;
  createTime: string;
}

export const listOfficeProducts = (params?: { category?: string; keyword?: string }) =>
  request<OfficeProduct[]>({ url: '/portal/open/office/list', method: 'get', params, withToken: false });

export const getOfficeProduct = (productId: string) =>
  request<OfficeProduct>({ url: `/portal/open/office/${productId}`, method: 'get', withToken: false, silent: true });

export const submitOfficeLead = (data: OfficeLeadForm) =>
  request<void>({ url: '/portal/user/office/lead', method: 'post', data });

export const listMyOfficeLeads = (params: { pageNum: number; pageSize: number }) =>
  request<PageResult<OfficeLeadItem>>({ url: '/portal/user/office/lead/list', method: 'get', params });

export const reportPromoVisit = (refCode: string, page: string) =>
  request<void>({ url: '/portal/open/office/visit', method: 'post', data: { refCode, page }, withToken: false, silent: true });

/** 「了解产品」地址：经后端记录点击（带推广渠道）后跳转到厂商页面 */
export const officeGoUrl = (productId: string, refCode?: string) =>
  `${import.meta.env.VITE_APP_BASE_API}/portal/open/office/go/${productId}` +
  (refCode ? `?ref=${encodeURIComponent(refCode)}` : '');

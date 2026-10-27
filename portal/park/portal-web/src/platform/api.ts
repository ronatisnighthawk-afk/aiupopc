import { type PageResult, request } from '@/utils/request';

/** 一张券（模型券充进 Token 余额，先扣券后扣余额；算力券审批算力申请时抵扣） */
export interface VoucherItem {
  voucherId: string;
  /** 1 模型券 2 算力券 */
  voucherType: string;
  voucherName: string;
  /** 面值（元） */
  amount: string;
  /** 剩余（元） */
  remainAmount: string;
  scopeNote?: string;
  /** 0 可用 1 已用完 2 已过期 3 已作废 */
  status: string;
  expireTime: string;
  /** 记入版本：park / edu / ai */
  edition?: string;
  createTime: string;
  voidAmount?: string;
}

export interface WalletInfo {
  /** Token 余额（元，含模型券还没用完的部分） */
  balance?: string;
  used?: string;
  requestCount?: number;
  /** 余额查不到时的提示 */
  error?: string;
  modelVoucherRemain: string;
  computeVoucherRemain: string;
  /** 最快到期的一张可用券（7 天内），没有为空 */
  expiring?: VoucherItem | null;
  vouchers: VoucherItem[];
}

/** 「我的申请」的一条：四类申请归一 */
export interface MyApplyItem {
  /** office / compute / coop / settle / student */
  kind: string;
  refId: string;
  /** AI 办公：1 申请试用 2 采购咨询；采购与合作：合作类型 */
  subType?: string;
  title: string;
  applicant?: string;
  status: string;
  /** todo / doing / done / closed */
  stage: string;
  /** 审核意见、回复 */
  note?: string;
  sourceHost?: string;
  /** 来源版本：park / edu，空为 AI 平台 */
  source?: string;
  submitTime: string;
  handleTime?: string;
  voucherNote?: string;
}

/** AIGC 创作平台里的一件作品 */
export interface AigcWorkItem {
  id: string;
  status: string;
  mode_label: string;
  model_label: string;
  prompt: string;
  poster_url: string;
  video_url: string;
  duration?: number;
  published: boolean;
  /** pending / approved / rejected */
  review_status: string;
  review_note?: string;
  /** park / edu：发布到哪个门户的作品展厅 */
  publish_target?: string;
  /** synced / failed / withdrawn */
  showroom_status?: string;
  /** 审核通过后的公开作品页 */
  page_url?: string;
  created_at: number;
}

export const getMyWallet = () => request<WalletInfo>({ url: '/portal/user/wallet', method: 'get' });

export const listMyApplies = (params: { kind?: string; pageNum: number; pageSize: number }) =>
  request<PageResult<MyApplyItem>>({ url: '/portal/user/apply/mine', method: 'get', params });

export const listMyAigcWorks = () =>
  request<{ studioUrl: string; works: AigcWorkItem[] }>({ url: '/portal/user/works', method: 'get' });

/** 一条站内消息（审核结果、申请进度、券到账 / 快到期 / 作废） */
export interface MessageItem {
  messageId: string;
  /** apply 申请进度 / wallet 钱包与券 */
  category: string;
  /** apply_result / apply_progress / voucher_issued / voucher_expiring / voucher_voided */
  event: string;
  title: string;
  content?: string;
  /** 点开去哪（AI 平台站内地址） */
  link?: string;
  /** 0 未读 1 已读 */
  readFlag: string;
  createTime: string;
}

export const listMyMessages = (params: { category?: string; unread?: boolean; pageNum: number; pageSize: number }) =>
  request<PageResult<MessageItem>>({ url: '/portal/user/message/list', method: 'get', params });

export const getUnreadCount = () =>
  request<{ count: number }>({ url: '/portal/user/message/unread', method: 'get', silent: true });

export const readMessage = (messageId: string) => request<void>({ url: `/portal/user/message/${messageId}/read`, method: 'put' });

export const readAllMessages = () => request<number>({ url: '/portal/user/message/read-all', method: 'put' });

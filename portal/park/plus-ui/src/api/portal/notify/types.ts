/** 一条站内消息（运营后台） */
export interface NoticeMessageVO {
  messageId: string | number;
  userId: string | number;
  userName?: string;
  phone?: string;
  /** apply 申请进度 / wallet 钱包与券 */
  category: string;
  /** apply_result / apply_progress / voucher_issued / voucher_expiring / voucher_voided */
  event: string;
  title: string;
  content?: string;
  link?: string;
  refKey?: string;
  /** 0 未读 1 已读 */
  readFlag: string;
  readTime?: string;
  createTime: string;
  /** 这条消息的短信状态，没有短信为空 */
  smsStatus?: string;
}

export interface NoticeMessageQuery extends PageQuery {
  phone?: string;
  event?: string;
  readFlag?: string;
}

/** 一条通知短信发送记录 */
export interface NoticeSmsVO {
  logId: string | number;
  messageId?: string | number;
  userId: string | number;
  userName?: string;
  phone?: string;
  event: string;
  title?: string;
  /** approved 审核通过 / rejected 审核未通过 */
  templateKey: string;
  templateId?: string;
  params?: string;
  /** 0 待发送 1 已提交 2 空跑 3 失败 4 没有手机号 5 测试号码不发 */
  status: string;
  bizId?: string;
  errorMsg?: string;
  tryCount?: number;
  sendTime?: string;
  createTime: string;
}

export interface NoticeSmsQuery extends PageQuery {
  phone?: string;
  status?: string;
  event?: string;
}

/** 短信现在是空跑还是真实发送 */
export interface NoticeSmsConfig {
  /** 阿里云短信服务配好了（不是测试模式） */
  smsService: boolean;
  approvedTemplate: string;
  rejectedTemplate: string;
  /** 只记录、不发 */
  dryRun: boolean;
  /** 哪些审核结果发短信：settle / student / compute */
  kinds: string[];
  testPrefixes: string[];
}

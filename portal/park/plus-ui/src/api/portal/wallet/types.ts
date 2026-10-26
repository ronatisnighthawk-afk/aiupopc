/** 券种与发放规则 */
export interface VoucherRuleVO {
  ruleId: string | number;
  ruleName: string;
  /** 1 模型券 2 算力券 */
  voucherType: string;
  amount: number | string;
  validDays: number;
  scopeNote?: string;
  /** none / park_settle / edu_student / edu_settle */
  triggerEvent: string;
  /** 自动发放：0 开启 1 关闭 */
  status: string;
  enableTime?: string;
  sort?: number;
  remark?: string;
  issuedCount?: number;
  updateByName?: string;
  updateTime?: string;
}

export interface VoucherRuleForm {
  ruleId?: string | number;
  ruleName: string;
  voucherType: string;
  amount: number;
  validDays: number;
  scopeNote?: string;
  triggerEvent: string;
  sort?: number;
  remark?: string;
}

/** 一张券 */
export interface VoucherVO {
  voucherId: string | number;
  userId: string | number;
  userName?: string;
  phone?: string;
  voucherType: string;
  voucherName: string;
  amount: number | string;
  remainAmount: number | string;
  scopeNote?: string;
  /** 0 可用 1 已用完 2 已过期 3 已作废 */
  status: string;
  expireTime: string;
  /** auto / batch */
  source: string;
  /** park / edu / ai */
  edition: string;
  batchNo?: string;
  refKey?: string;
  voidAmount?: number | string;
  voidTime?: string;
  remark?: string;
  createByName?: string;
  createTime: string;
}

export interface VoucherQuery extends PageQuery {
  phone?: string;
  voucherType?: string;
  status?: string;
  edition?: string;
  source?: string;
  batchNo?: string;
}

/** 批量发放 */
export interface VoucherBatchForm {
  ruleId?: string | number;
  /** edition / phones */
  targetType: string;
  targetEdition?: string;
  verifiedOnly?: boolean;
  phones?: string;
  edition?: string;
  remark?: string;
}

export interface VoucherBatchPreview {
  token: string;
  count: number;
  voucherName: string;
  voucherType: string;
  amount: number | string;
  validDays: number;
  totalAmount: number | string;
  expireDate: string;
  edition: string;
  sample: Array<{ userId: string | number; userName?: string; nickName?: string; phone?: string; sites?: string }>;
  unmatched: string[];
  unmatchedCount: number;
  invalid: string[];
}

export interface VoucherBatchVO {
  batchNo: string;
  voucherType: string;
  voucherName: string;
  amount: number | string;
  validDays: number;
  targetType: string;
  targetValue: string;
  edition: string;
  userCount: number;
  issuedCount: number;
  failedCount: number;
  /** 0 发放中 1 已完成 2 部分失败 */
  status: string;
  failNote?: string;
  remark?: string;
  createByName?: string;
  createTime: string;
}

/** 券补报表的一行（edition 为 all 的是合计行） */
export interface VoucherReportRow {
  edition: string;
  editionLabel: string;
  voucherType?: string;
  voucherTypeLabel: string;
  issueAmount: number | string;
  issueCount: number;
  issueUsers: number;
  useAmount: number | string;
  useUsers: number;
  voidAmount: number | string;
  voidUsers: number;
  remainAmount: number | string;
  remainUsers: number;
}

/** 申请中心的一行 */
export interface ApplyCenterVO {
  /** office / compute / coop / settle / student */
  kind: string;
  refId: string | number;
  subType?: string;
  title: string;
  applicant?: string;
  contactName?: string;
  contactPhone?: string;
  status: string;
  /** todo / doing / done / closed */
  stage: string;
  note?: string;
  sourceHost?: string;
  /** park / edu，空为 AI 平台 */
  source?: string;
  submitTime: string;
  handleTime?: string;
  platformUserId?: string | number;
  extApplyId?: string | number;
  voucherNote?: string;
}

export interface ApplyCenterQuery extends PageQuery {
  kind?: string;
  stage?: string;
  source?: string;
  keyword?: string;
}

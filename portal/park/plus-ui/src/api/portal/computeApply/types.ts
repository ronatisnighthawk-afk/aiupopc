export interface PortalComputeApplyVO extends BaseEntity {
  applyId: string | number;
  computeId: string | number;
  computeName: string;
  companyName: string;
  contactName: string;
  contactPhone: string;
  quantity: number;
  durationMonths: number;
  purpose: string;
  /** 来源站点（提交时访问的域名） */
  sourceHost?: string;
  /** 来源版本（park 园区版 / edu 校园版），空为平台自己的用户 */
  extSource?: string;
  /** 来源版本里的用户ID */
  extUserId?: string | number;
  status: string;
  auditRemark: string;
  auditBy?: string | number;
  auditByName: string;
  auditTime: string;
  createByName: string;
}

export interface PortalComputeApplyQuery extends PageQuery {
  companyName?: string;
  contactPhone?: string;
  computeName?: string;
  status?: string;
}

export interface PortalComputeApplyAuditForm {
  applyId?: string | number;
  status: string;
  auditRemark?: string;
}

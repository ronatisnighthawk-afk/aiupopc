export interface PortalCooperationApplyVO extends BaseEntity {
  applyId: string | number;
  coopType: string;
  orgName: string;
  contactName: string;
  contactPhone: string;
  email: string;
  content: string;
  status: string;
  auditRemark: string;
  auditBy?: string | number;
  auditByName: string;
  auditTime: string;
  createByName: string;
}

export interface PortalCooperationApplyQuery extends PageQuery {
  coopType?: string;
  orgName?: string;
  contactPhone?: string;
  status?: string;
}

export interface PortalCooperationApplyAuditForm {
  applyId?: string | number;
  status: string;
  auditRemark?: string;
}

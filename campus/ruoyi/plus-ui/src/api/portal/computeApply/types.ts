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

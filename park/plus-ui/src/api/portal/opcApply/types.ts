export interface PortalOpcApplyVO extends BaseEntity {
  applyId: string | number;
  applicantName: string;
  contactPhone: string;
  email: string;
  entityType: string;
  companyName: string;
  creditCode: string;
  industry: string;
  settleType: string;
  teamSize: number;
  projectName: string;
  projectIntro: string;
  serviceNeeds: string;
  status: string;
  auditRemark: string;
  auditBy?: string | number;
  auditByName: string;
  auditTime: string;
  createByName: string;
}

export interface PortalOpcApplyQuery extends PageQuery {
  applicantName?: string;
  contactPhone?: string;
  projectName?: string;
  industry?: string;
  status?: string;
}

export interface PortalOpcApplyAuditForm {
  applyId?: string | number;
  status: string;
  auditRemark?: string;
}

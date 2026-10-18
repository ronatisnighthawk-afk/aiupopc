export interface PortalStudentAuthVO extends BaseEntity {
  authId: string | number;
  realName: string;
  school: string;
  college: string;
  degree: string;
  entryYear: number;
  chsiCode: string;
  contactPhone: string;
  track: string;
  status: string;
  auditRemark: string;
  auditBy?: string | number;
  auditByName: string;
  auditTime: string;
  quotaStatus: string;
  quotaRemark: string;
  createByName: string;
}

export interface PortalStudentAuthQuery extends PageQuery {
  realName?: string;
  school?: string;
  chsiCode?: string;
  degree?: string;
  status?: string;
}

export interface PortalStudentAuthAuditForm {
  authId?: string | number;
  status: string;
  auditRemark?: string;
}

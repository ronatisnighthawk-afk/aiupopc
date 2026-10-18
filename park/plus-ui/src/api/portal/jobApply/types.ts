export interface PortalJobApplyVO extends BaseEntity {
  applyId: string | number;
  jobId: string | number;
  jobTitle: string;
  company: string;
  name: string;
  phone: string;
  email: string;
  education: string;
  school: string;
  major: string;
  graduationYear: string;
  selfIntro: string;
  resumeUrl: string;
  status: string;
  auditRemark: string;
  auditBy?: string | number;
  auditByName: string;
  auditTime: string;
  createByName: string;
}

export interface PortalJobApplyQuery extends PageQuery {
  jobTitle?: string;
  name?: string;
  phone?: string;
  status?: string;
}

export interface PortalJobApplyAuditForm {
  applyId?: string | number;
  status: string;
  auditRemark?: string;
}

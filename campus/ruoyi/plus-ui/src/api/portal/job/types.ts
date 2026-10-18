export interface PortalJobVO extends BaseEntity {
  jobId: string | number;
  title: string;
  company: string;
  city: string;
  jobType: string;
  category: string;
  salary: string;
  education: string;
  experience: string;
  headcount?: number;
  tags: string;
  description: string;
  isRecommend: string;
  sort: number;
  publishTime: string;
  viewCount: number;
  status: string;
  remark: string;
  track: string;
  deadline: string;
  publisherId?: string | number;
  publisherName: string;
  contactInfo: string;
  auditStatus: string;
  auditRemark: string;
}

export interface PortalJobForm extends BaseEntity {
  jobId?: string | number;
  title?: string;
  company?: string;
  city?: string;
  jobType?: string;
  category?: string;
  salary?: string;
  education?: string;
  experience?: string;
  headcount?: number;
  tags?: string;
  description?: string;
  isRecommend?: string;
  sort?: number;
  publishTime?: string;
  status?: string;
  remark?: string;
  track?: string;
  deadline?: string;
  contactInfo?: string;
}

export interface PortalJobQuery extends PageQuery {
  title?: string;
  company?: string;
  jobType?: string;
  category?: string;
  track?: string;
  status?: string;
  auditStatus?: string;
}

export interface PortalJobAuditForm {
  jobId?: string | number;
  status: string;
  auditRemark?: string;
}

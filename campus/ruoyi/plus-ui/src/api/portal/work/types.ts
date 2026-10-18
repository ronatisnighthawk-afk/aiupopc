export interface PortalWorkVO extends BaseEntity {
  workId: string | number;
  title: string;
  workType: string;
  track: string;
  linkUrl: string;
  description: string;
  tags: string;
  auditStatus: string;
  auditRemark: string;
  auditByName: string;
  auditTime: string;
  viewCount: number;
  createBy?: string | number;
  authorName: string;
  authorVerified: boolean;
}

export interface PortalWorkQuery extends PageQuery {
  title?: string;
  workType?: string;
  track?: string;
  auditStatus?: string;
}

export interface PortalWorkAuditForm {
  workId?: string | number;
  /** 1通过 2驳回 3下架 */
  status: string;
  auditRemark?: string;
}

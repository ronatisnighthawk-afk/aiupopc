export interface PortalAgentVO extends BaseEntity {
  agentId: string | number;
  name: string;
  category: string;
  icon: string;
  description: string;
  tags: string;
  appUrl: string;
  openMode: string;
  needLogin: string;
  isRecommend: string;
  sort: number;
  viewCount: number;
  status: string;
  remark: string;
}

export interface PortalAgentQuery extends PageQuery {
  name?: string;
  category?: string;
  status?: string;
}

export interface PortalAgentForm {
  agentId?: string | number;
  name?: string;
  category?: string;
  icon?: string;
  description?: string;
  tags?: string;
  appUrl?: string;
  openMode?: string;
  needLogin?: string;
  isRecommend?: string;
  sort?: number;
  status?: string;
  remark?: string;
}

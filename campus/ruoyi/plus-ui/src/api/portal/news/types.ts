export interface PortalNewsVO extends BaseEntity {
  newsId: string | number;
  title: string;
  category: string;
  cover: string;
  summary: string;
  content: string;
  source: string;
  isTop: string;
  publishTime: string;
  viewCount: number;
  status: string;
  remark: string;
}

export interface PortalNewsQuery extends PageQuery {
  title?: string;
  category?: string;
  status?: string;
}

export interface PortalNewsForm {
  newsId?: string | number;
  title?: string;
  category?: string;
  cover?: string;
  summary?: string;
  content?: string;
  source?: string;
  isTop?: string;
  publishTime?: string;
  status?: string;
  remark?: string;
}

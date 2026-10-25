export interface PortalOfficeProductVO extends BaseEntity {
  productId: string | number;
  name: string;
  vendor: string;
  category: string;
  slogan: string;
  description: string;
  highlights: string;
  scenarios: string;
  audience: string;
  priceNote: string;
  trialEnabled: string;
  officialUrl: string;
  promoUrl: string;
  tags: string;
  isRecommend: string;
  sort: number;
  status: string;
  remark: string;
  clickCount?: number;
  leadCount?: number;
}

export interface PortalOfficeProductForm extends BaseEntity {
  productId?: string | number;
  name: string;
  vendor: string;
  category: string;
  slogan: string;
  description: string;
  highlights: string;
  scenarios: string;
  audience: string;
  priceNote: string;
  trialEnabled: string;
  officialUrl: string;
  promoUrl: string;
  tags: string;
  isRecommend: string;
  sort: number;
  status: string;
  remark: string;
}

export interface PortalOfficeProductQuery extends PageQuery {
  name?: string;
  vendor?: string;
  category?: string;
  status?: string;
}

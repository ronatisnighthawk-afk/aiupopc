export interface PortalOfficeLeadVO extends BaseEntity {
  leadId: string | number;
  productId?: string | number;
  productName: string;
  leadType: string;
  companyName: string;
  contactName: string;
  contactPhone: string;
  seats?: number;
  message: string;
  refCode: string;
  refName: string;
  sourceHost: string;
  status: string;
  followNote: string;
  followByName: string;
  followTime: string;
  createByName: string;
}

export interface PortalOfficeLeadQuery extends PageQuery {
  productName?: string;
  leadType?: string;
  companyName?: string;
  contactPhone?: string;
  refCode?: string;
  status?: string;
}

export interface PortalOfficeLeadFollowForm {
  leadId?: string | number;
  status: string;
  note?: string;
}

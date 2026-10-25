export interface PortalPromoChannelVO extends BaseEntity {
  channelId: string | number;
  code: string;
  name: string;
  owner: string;
  contact: string;
  status: string;
  remark: string;
  visitCount?: number;
  visitorCount?: number;
  clickCount?: number;
  leadCount?: number;
  dealCount?: number;
}

export interface PortalPromoChannelForm extends BaseEntity {
  channelId?: string | number;
  code: string;
  name: string;
  owner: string;
  contact: string;
  status: string;
  remark: string;
}

export interface PortalPromoChannelQuery extends PageQuery {
  code?: string;
  name?: string;
  owner?: string;
  status?: string;
}

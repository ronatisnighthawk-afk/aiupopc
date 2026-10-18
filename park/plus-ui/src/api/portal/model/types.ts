export interface PortalModelVO extends BaseEntity {
  modelId: string | number;
  modelName: string;
  displayName: string;
  vendor: string;
  modelType: string;
  tags: string;
  contextLength: string;
  description: string;
  inputPrice?: number;
  outputPrice?: number;
  priceUnit: string;
  priceNote: string;
  icon: string;
  isRecommend: string;
  sort: number;
  source: string;
  status: string;
  remark: string;
}

export interface PortalModelQuery extends PageQuery {
  modelName?: string;
  vendor?: string;
  modelType?: string;
  status?: string;
}

export interface PortalModelForm {
  modelId?: string | number;
  modelName?: string;
  displayName?: string;
  vendor?: string;
  modelType?: string;
  tags?: string;
  contextLength?: string;
  description?: string;
  inputPrice?: number;
  outputPrice?: number;
  priceUnit?: string;
  priceNote?: string;
  icon?: string;
  isRecommend?: string;
  sort?: number;
  source?: string;
  status?: string;
  remark?: string;
}

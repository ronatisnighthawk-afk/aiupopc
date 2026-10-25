export interface PortalComputeVO extends BaseEntity {
  computeId: string | number;
  name: string;
  gpuModel: string;
  gpuCount?: number;
  gpuMemory: string;
  cpu: string;
  memory: string;
  storage: string;
  deployType: string;
  isDomestic: string;
  price?: number;
  priceUnit: string;
  minTerm: string;
  stockStatus: string;
  tags: string;
  description: string;
  isRecommend: string;
  sort: number;
  status: string;
  remark: string;
}

export interface PortalComputeQuery extends PageQuery {
  name?: string;
  gpuModel?: string;
  deployType?: string;
  status?: string;
}

export interface PortalComputeForm {
  computeId?: string | number;
  name?: string;
  gpuModel?: string;
  gpuCount?: number;
  gpuMemory?: string;
  cpu?: string;
  memory?: string;
  storage?: string;
  deployType?: string;
  isDomestic?: string;
  price?: number;
  priceUnit?: string;
  minTerm?: string;
  stockStatus?: string;
  tags?: string;
  description?: string;
  isRecommend?: string;
  sort?: number;
  status?: string;
  remark?: string;
}

export interface PortalRedeemCodeVO extends BaseEntity {
  codeId: string | number;
  code: string;
  batchNo: string;
  batchName: string;
  amount: number;
  status: string;
  expireTime: string;
  usedByName: string;
  usedTime: string;
  usedQuota?: number;
  remark: string;
  createByName: string;
}

export interface PortalRedeemCodeQuery extends PageQuery {
  code?: string;
  batchNo?: string;
  batchName?: string;
  status?: string;
}

export interface PortalRedeemCodeGenerateForm {
  count: number;
  amount: number;
  batchName: string;
  expireTime?: string;
  remark?: string;
}

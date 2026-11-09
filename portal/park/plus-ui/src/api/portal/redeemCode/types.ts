export interface PortalRedeemCodeVO extends BaseEntity {
  codeId: string | number;
  code: string;
  batchNo: string;
  batchName: string;
  amount: number;
  status: string;
  expireTime: string;
  usedByName: string;
  /** 兑换用户来自的版本（park / edu），空为本平台的用户 */
  usedSource?: string;
  /** 其他版本用户的账号名称快照 */
  usedName?: string;
  usedTime: string;
  usedQuota?: number;
  /** 客户备注（同一次生成写入同一备注） */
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

export interface PortalStatsVO {
  /** 待审核的入驻申请 */
  pendingOpcApply: number;
  /** 待处理的承接报名与投递 */
  pendingJobApply: number;
  /** 待对接的服务申请与合作意向 */
  pendingCooperationApply: number;
  /** 待审核的算力申请 */
  pendingComputeApply: number;
  /** 门户用户发布、待审核的需求 */
  pendingTask: number;
  /** 待审核的作品 */
  pendingWork: number;
  /** 已上架需求 */
  jobCount: number;
  modelCount: number;
  agentCount: number;
  computeCount: number;
  newsCount: number;
  /** 公开作品 */
  workCount: number;
  /** 已入驻 OPC */
  settledCount: number;
  /** 注册会员 */
  memberCount: number;
  /** 累计承接报名 */
  matchCount: number;
  /** 累计服务申请 */
  serviceCount: number;
}

/** 分布类数据：name 为字典值 */
export interface NameValue {
  name: string;
  value: number;
}

export interface CockpitEvent {
  time: string;
  /** 入驻申请 / 承接报名 / 服务申请 / 需求发布 */
  type: string;
  text: string;
  tag: string;
}

export interface CockpitTokenStats {
  connected: boolean;
  message?: string;
  calls?: number;
  tokens?: number;
  amount?: number;
  byModel?: NameValue[];
  byDay?: { day: string; calls: number; tokens: number }[];
}

export interface PortalCockpitVO {
  totals: PortalStatsVO;
  industryDist: NameValue[];
  entityDist: NameValue[];
  settleTypeDist: NameValue[];
  /** 近 12 周累计入驻 */
  settleTrend: NameValue[];
  demandTypeDist: NameValue[];
  demandTrackDist: NameValue[];
  serviceTypeDist: NameValue[];
  serviceStatusDist: NameValue[];
  matchStatusDist: NameValue[];
  events: CockpitEvent[];
  token: CockpitTokenStats;
  generatedAt: string;
}

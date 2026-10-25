export interface PortalStatsVO {
  pendingOpcApply: number;
  pendingJobApply: number;
  pendingCooperationApply: number;
  pendingComputeApply: number;
  jobCount: number;
  modelCount: number;
  agentCount: number;
  computeCount: number;
  newsCount: number;
  /** 待审核的学生认证 */
  pendingStudentAuth: number;
  /** 门户用户发布、待审核的任务 */
  pendingTask: number;
  /** 待审核的作品 */
  pendingWork: number;
  /** 已通过认证的学生 */
  verifiedStudentCount: number;
  /** 公开作品 */
  workCount: number;
}

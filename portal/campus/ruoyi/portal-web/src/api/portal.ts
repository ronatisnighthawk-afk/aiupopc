import { type PageResult, request } from '@/utils/request';

export interface ModelItem {
  modelId: string;
  modelName: string;
  displayName: string;
  vendor: string;
  modelType: string;
  tags: string;
  contextLength: string;
  description: string;
  inputPrice?: number | null;
  outputPrice?: number | null;
  priceUnit: string;
  priceNote: string;
  icon: string;
  isRecommend: string;
}

export interface AgentItem {
  agentId: string;
  name: string;
  category: string;
  icon: string;
  description: string;
  tags: string;
  appUrl: string;
  openMode: string;
  needLogin: string;
  isRecommend: string;
  viewCount: number;
}

export interface ComputeItem {
  computeId: string;
  name: string;
  gpuModel: string;
  gpuCount?: number | null;
  gpuMemory: string;
  cpu: string;
  memory: string;
  storage: string;
  deployType: string;
  isDomestic: string;
  price?: number | null;
  priceUnit: string;
  minTerm: string;
  stockStatus: string;
  tags: string;
  description: string;
  isRecommend: string;
}

export interface NewsItem {
  newsId: string;
  title: string;
  category: string;
  cover: string;
  summary: string;
  content?: string;
  source: string;
  isTop: string;
  publishTime: string;
  viewCount: number;
}

export interface JobItem {
  jobId: string;
  title: string;
  company: string;
  city: string;
  jobType: string;
  category: string;
  salary: string;
  education: string;
  experience: string;
  headcount?: number | null;
  tags: string;
  description?: string;
  isRecommend: string;
  publishTime: string;
  viewCount: number;
  track?: string | null;
  deadline?: string | null;
  /** 以下只在「我发布的任务」里有值 */
  status?: string;
  auditStatus?: string;
  auditRemark?: string;
  createTime?: string;
}

export interface HomeData {
  models: ModelItem[];
  agents: AgentItem[];
  computes: ComputeItem[];
  news: NewsItem[];
  jobs: JobItem[];
}

/** 各类申请的公共字段 */
interface ApplyState {
  status: string;
  auditRemark: string;
  auditTime: string;
  createTime: string;
}

export interface ComputeApplyForm {
  computeId: string;
  companyName: string;
  contactName: string;
  contactPhone: string;
  quantity: number;
  durationMonths: number;
  purpose: string;
}

export interface ComputeApplyItem extends ApplyState {
  applyId: string;
  computeName: string;
  companyName: string;
  contactName: string;
  contactPhone: string;
  quantity: number;
  durationMonths: number;
  purpose: string;
}

export interface OpcApplyForm {
  applicantName: string;
  contactPhone: string;
  email: string;
  entityType: string;
  companyName: string;
  creditCode: string;
  industry: string;
  settleType: string;
  teamSize: number;
  projectName: string;
  projectIntro: string;
  serviceNeeds: string;
}

export interface OpcApplyItem extends OpcApplyForm, ApplyState {
  applyId: string;
}

export interface JobApplyForm {
  jobId: string;
  name: string;
  phone: string;
  email: string;
  education: string;
  school: string;
  major: string;
  graduationYear: string;
  selfIntro: string;
  resumeUrl: string;
}

export interface JobApplyItem extends JobApplyForm, ApplyState {
  applyId: string;
  jobTitle: string;
  company: string;
}

export interface CooperationApplyForm {
  coopType: string;
  orgName: string;
  contactName: string;
  contactPhone: string;
  email: string;
  content: string;
}

export interface CooperationApplyItem extends CooperationApplyForm, ApplyState {
  applyId: string;
}

export interface StudentAuthForm {
  realName: string;
  school: string;
  college: string;
  degree: string;
  entryYear?: number;
  chsiCode: string;
  contactPhone: string;
  track: string;
}

export interface StudentAuthItem extends StudentAuthForm, ApplyState {
  authId: string;
  /** 额度发放状态（0未发放 1已发放 2发放失败） */
  quotaStatus: string;
  quotaRemark: string;
}

export interface TaskSubmitForm {
  title: string;
  company: string;
  jobType: string;
  track: string;
  salary: string;
  city: string;
  headcount: number;
  deadline?: string;
  tags: string;
  description: string;
  contactInfo: string;
}

export interface MemberProfile {
  userId: string;
  displayName: string;
  bio?: string | null;
  skills?: string | null;
  track?: string | null;
  homepageUrl?: string | null;
  /** 是否公开学校名称（Y/N） */
  showSchool?: string;
  verified: boolean;
  /** 公开主页上：已认证且本人同意公开时才有；自己的资料里：已认证就有 */
  school?: string | null;
  workCount: number;
}

export interface MemberProfileForm {
  displayName: string;
  bio: string;
  skills: string;
  track: string;
  homepageUrl: string;
  showSchool: string;
}

export interface WorkItem {
  workId: string;
  title: string;
  workType: string;
  track?: string | null;
  linkUrl: string;
  description?: string | null;
  tags?: string | null;
  viewCount: number;
  createBy: string;
  authorName: string;
  authorVerified: boolean;
  createTime: string;
  updateTime?: string;
  /** 来源：空为成员自己提交，aigc 为 AIGC 创作平台审核通过后同步（显示「AI 生成」标识） */
  source?: string | null;
  /** AIGC 作品的视频封面、视频地址 */
  coverUrl?: string | null;
  mediaUrl?: string | null;
  /** 以下只在「我的作品」里有值 */
  auditStatus?: string;
  auditRemark?: string | null;
}

export interface WorkForm {
  workId?: string;
  title: string;
  workType: string;
  track: string;
  linkUrl: string;
  description: string;
  tags: string;
}

type Paging = { pageNum: number; pageSize: number };

export const getHome = () => request<HomeData>({ url: '/portal/open/home', method: 'get' });

export const listModels = () => request<ModelItem[]>({ url: '/portal/open/model/list', method: 'get' });

export const listAgents = () => request<AgentItem[]>({ url: '/portal/open/agent/list', method: 'get' });

export const getAgent = (agentId: string) => request<AgentItem>({ url: `/portal/open/agent/${agentId}`, method: 'get' });

export const listComputes = () => request<ComputeItem[]>({ url: '/portal/open/compute/list', method: 'get' });

export const listNews = (params: { category?: string } & Paging) =>
  request<PageResult<NewsItem>>({ url: '/portal/open/news/list', method: 'get', params });

export const getNews = (newsId: string) => request<NewsItem>({ url: `/portal/open/news/${newsId}`, method: 'get' });

export const listJobs = (params: { jobType?: string; category?: string; track?: string; keyword?: string } & Paging) =>
  request<PageResult<JobItem>>({ url: '/portal/open/job/list', method: 'get', params });

export const getJob = (jobId: string) => request<JobItem>({ url: `/portal/open/job/${jobId}`, method: 'get' });

export const submitComputeApply = (data: ComputeApplyForm) =>
  request<void>({ url: '/portal/user/computeApply', method: 'post', data });

export const listMyComputeApply = (params: Paging) =>
  request<PageResult<ComputeApplyItem>>({ url: '/portal/user/computeApply/list', method: 'get', params });

export const cancelComputeApply = (applyId: string) =>
  request<void>({ url: `/portal/user/computeApply/${applyId}/cancel`, method: 'put' });

export const submitOpcApply = (data: OpcApplyForm) => request<void>({ url: '/portal/user/opcApply', method: 'post', data });

export const listMyOpcApply = (params: Paging) =>
  request<PageResult<OpcApplyItem>>({ url: '/portal/user/opcApply/list', method: 'get', params });

export const cancelOpcApply = (applyId: string) =>
  request<void>({ url: `/portal/user/opcApply/${applyId}/cancel`, method: 'put' });

export const submitJobApply = (data: JobApplyForm) => request<void>({ url: '/portal/user/jobApply', method: 'post', data });

export const listMyJobApply = (params: Paging) =>
  request<PageResult<JobApplyItem>>({ url: '/portal/user/jobApply/list', method: 'get', params });

export const cancelJobApply = (applyId: string) =>
  request<void>({ url: `/portal/user/jobApply/${applyId}/cancel`, method: 'put' });

export const submitCooperationApply = (data: CooperationApplyForm) =>
  request<void>({ url: '/portal/user/cooperationApply', method: 'post', data });

export const listMyCooperationApply = (params: Paging) =>
  request<PageResult<CooperationApplyItem>>({ url: '/portal/user/cooperationApply/list', method: 'get', params });

export const cancelCooperationApply = (applyId: string) =>
  request<void>({ url: `/portal/user/cooperationApply/${applyId}/cancel`, method: 'put' });

/** 我的学生认证（最近一次），没提交过时返回 null */
export const getMyStudentAuth = () => request<StudentAuthItem | null>({ url: '/portal/user/studentAuth', method: 'get' });

export const submitStudentAuth = (data: StudentAuthForm) =>
  request<void>({ url: '/portal/user/studentAuth', method: 'post', data });

export const cancelStudentAuth = (authId: string) =>
  request<void>({ url: `/portal/user/studentAuth/${authId}/cancel`, method: 'put' });

/** 发布任务（审核通过后上架） */
export const submitTask = (data: TaskSubmitForm) => request<void>({ url: '/portal/user/task', method: 'post', data });

export const listMyTasks = (params: Paging) =>
  request<PageResult<JobItem>>({ url: '/portal/user/task/list', method: 'get', params });

export const cancelTask = (jobId: string) => request<void>({ url: `/portal/user/task/${jobId}/cancel`, method: 'put' });

/** 成员公开主页（不存在或已隐藏时接口返回失败，调用方用 silent 自己处理） */
export const getMember = (userId: string) =>
  request<MemberProfile>({ url: `/portal/open/member/${userId}`, method: 'get', silent: true });

export const listWorks = (params: { track?: string; workType?: string; userId?: string } & Paging) =>
  request<PageResult<WorkItem>>({ url: '/portal/open/work/list', method: 'get', params, withToken: false });

export const getWork = (workId: string) =>
  request<WorkItem>({ url: `/portal/open/work/${workId}`, method: 'get', silent: true });

export const getMyProfile = () => request<MemberProfile>({ url: '/portal/user/profile', method: 'get' });

export const saveMyProfile = (data: MemberProfileForm) =>
  request<void>({ url: '/portal/user/profile', method: 'put', data });

export const listMyWorks = (params: Paging) =>
  request<PageResult<WorkItem>>({ url: '/portal/user/work/list', method: 'get', params });

export const submitWork = (data: WorkForm) => request<void>({ url: '/portal/user/work', method: 'post', data });

export const updateWork = (data: WorkForm) => request<void>({ url: '/portal/user/work', method: 'put', data });

export const deleteWork = (workId: string) => request<void>({ url: `/portal/user/work/${workId}`, method: 'delete' });

// ---------------------------------------------------------------- 单点登录与 AI 账号

/** 一次性登录票据：带去 AIGC 创作台换取登录态（2 分钟内有效，只能用一次） */
/** 单点登录票据；target 为门户（park / edu）时由账号中心签发，只能由该门户换取 */
export const getSsoTicket = (target?: string) =>
  request<{ ticket: string }>({ url: '/portal/user/sso/ticket', method: 'post', params: target ? { target } : undefined });

export interface MyToken {
  username: string;
  keyMasked: string;
  /** 余额（元） */
  balance: number;
  /** 累计消耗（元） */
  used: number;
  requestCount: number;
}

export interface TokenLog {
  time: string;
  model: string;
  amount: number;
  tokens: number;
  content: string;
}

/** 我的 Token 平台账号（第一次访问时自动开通） */
export const getMyToken = () => request<MyToken>({ url: '/portal/user/token', method: 'get' });

/** 完整令牌，点「复制」时才取 */
export const getMyTokenKey = () => request<{ key: string }>({ url: '/portal/user/token/key', method: 'post' });

export const listMyTokenLogs = (page = 1) =>
  request<TokenLog[]>({ url: '/portal/user/token/logs', method: 'get', params: { page, size: 10 } });

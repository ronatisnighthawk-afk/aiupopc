// 与后台字典保持一致（portal_* 字典），门户直接使用，避免匿名访问字典接口

export interface Option {
  value: string;
  label: string;
}

type TagType = 'primary' | 'success' | 'info' | 'warning' | 'danger';

type StatusMap = Record<string, { label: string; type: TagType }>;

export const modelTypes: Option[] = [
  { value: '1', label: '文本' },
  { value: '2', label: '多模态' },
  { value: '3', label: '图像' },
  { value: '4', label: '视频' },
  { value: '5', label: '语音' },
  { value: '6', label: '向量' }
];

export const agentCategories: Option[] = [
  { value: '1', label: '智能客服' },
  { value: '2', label: '营销文案' },
  { value: '3', label: '办公助手' },
  { value: '4', label: '研发助手' },
  { value: '5', label: '数据分析' },
  { value: '6', label: '政务服务' },
  { value: '9', label: '其他' }
];

export const deployTypes: Option[] = [
  { value: '1', label: '裸金属' },
  { value: '2', label: '虚拟机' },
  { value: '3', label: '容器' }
];

export const newsCategories: Option[] = [
  { value: '1', label: '社区动态' },
  { value: '2', label: '政策解读' },
  { value: '3', label: '行业观察' },
  { value: '4', label: '活动培训' },
  { value: '5', label: '成果案例' },
  { value: '6', label: '通知公告' }
];

/** 入驻：主体类型 */
export const opcEntityTypes: Option[] = [
  { value: '1', label: '自然人创业者（拟注册）' },
  { value: '2', label: '一人有限责任公司' },
  { value: '3', label: '个体工商户' },
  { value: '4', label: '微型企业' }
];

/** 入驻：产业方向 */
export const opcIndustries: Option[] = [
  { value: '1', label: '人工智能应用开发' },
  { value: '2', label: '大模型应用' },
  { value: '3', label: '数字文创' },
  { value: '4', label: '工业设计' },
  { value: '5', label: '跨境电商及现代商贸' },
  { value: '6', label: '硬科技服务' },
  { value: '9', label: '其他' }
];

/** 入驻：入驻形式 */
export const opcSettleTypes: Option[] = [
  { value: '1', label: '线下工位入驻' },
  { value: '2', label: '集群注册入驻' }
];

/** 入驻：希望获得的支持，提交时以逗号拼接 */
export const opcServiceNeeds: string[] = [
  '算力与模型 Token',
  '注册代办',
  '财税代账',
  '法律与知识产权',
  '项目订单对接',
  '定向培训',
  '人才公寓',
  '政策申报',
  '投融资对接'
];

export const jobTypes: Option[] = [
  { value: '1', label: '企业 AI 需求' },
  { value: '2', label: '内容创作任务' },
  { value: '3', label: '电商服务任务' },
  { value: '4', label: '商品货盘' },
  { value: '5', label: '产业场景' },
  { value: '6', label: '人才招聘' }
];

/** 需求类型标签配色 */
export const jobTypeClass = (jobType?: string) =>
  ({ '2': 'tag--blue', '3': 'tag--gold', '6': 'tag--gray' })[jobType || ''] || '';

export const jobCategories: Option[] = [
  { value: '1', label: '技术研发' },
  { value: '2', label: '人工智能' },
  { value: '3', label: '产品设计' },
  { value: '4', label: '运营市场' },
  { value: '5', label: '综合行政' },
  { value: '9', label: '其他' }
];

export const educationOptions = ['大专', '本科', '硕士', '博士', '其他'];

export const cooperationTypes: Option[] = [
  { value: '8', label: '社区共建 / 预约演示' },
  { value: '1', label: '算力合作' },
  { value: '2', label: '模型合作' },
  { value: '3', label: '智能体/应用上架' },
  { value: '4', label: '场景与项目订单' },
  { value: '5', label: '校企人才共育' },
  { value: '6', label: '投融资合作' },
  { value: '7', label: '需求与帮助' },
  { value: '11', label: '工商注册' },
  { value: '12', label: '财税代账' },
  { value: '13', label: '法律咨询' },
  { value: '14', label: '知识产权' },
  { value: '15', label: '融资对接' },
  { value: '16', label: '空间工位' },
  { value: '17', label: '算力与模型' },
  { value: '18', label: '人才招聘' },
  { value: '19', label: '政策申报辅导' },
  { value: '20', label: '活动报名' },
  { value: '9', label: '其他' }
];

export const stockStatuses: StatusMap = {
  '0': { label: '库存充足', type: 'success' },
  '1': { label: '库存紧张', type: 'warning' },
  '2': { label: '已售罄', type: 'danger' }
};

/** 各类申请共用的状态（0待审核 1已通过 2已驳回 3已取消），门户按场景换一种说法 */
export const applyStatuses: StatusMap = {
  '0': { label: '待审核', type: 'warning' },
  '1': { label: '已通过', type: 'success' },
  '2': { label: '已驳回', type: 'danger' },
  '3': { label: '已取消', type: 'info' }
};

/** 承接报名状态 */
export const jobApplyStatuses: StatusMap = {
  '0': { label: '已报名', type: 'warning' },
  '1': { label: '已选定承接', type: 'success' },
  '2': { label: '未入选', type: 'danger' },
  '3': { label: '已撤回', type: 'info' }
};

export const cooperationStatuses: StatusMap = {
  '0': { label: '待对接', type: 'warning' },
  '1': { label: '已对接', type: 'success' },
  '2': { label: '已关闭', type: 'danger' },
  '3': { label: '已取消', type: 'info' }
};

/** 赛道，与 site.tracks 的顺序一致 */
export const trackOptions: Option[] = [
  { value: '1', label: 'AI+电商营销' },
  { value: '2', label: 'AI+数字内容' },
  { value: '3', label: 'AI 应用开发' },
  { value: '4', label: 'AI+产业升级' }
];

/** 作品类型 */
export const workTypes: Option[] = [
  { value: '1', label: '短视频' },
  { value: '2', label: '设计作品' },
  { value: '3', label: '小程序/应用' },
  { value: '4', label: '智能体' },
  { value: '5', label: '文章/报告' },
  { value: '9', label: '其他' }
];

/** 我的作品：审核状态 */
export const workStatuses: StatusMap = {
  '0': { label: '审核中', type: 'warning' },
  '1': { label: '已公开', type: 'success' },
  '2': { label: '未通过', type: 'danger' },
  '3': { label: '已下架', type: 'info' }
};

/** 我发布的需求：审核状态 */
export const taskAuditStatuses: StatusMap = {
  '0': { label: '审核中', type: 'warning' },
  '1': { label: '已上架', type: 'success' },
  '2': { label: '未通过', type: 'danger' },
  '3': { label: '已撤回', type: 'info' }
};

export const labelOf = (options: Option[], value?: string) => options.find(item => item.value === value)?.label ?? '';

export const splitTags = (tags?: string) =>
  (tags || '')
    .split(/[,，]/)
    .map(tag => tag.trim())
    .filter(Boolean);

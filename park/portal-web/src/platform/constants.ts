/**
 * 平台「企业采购与合作」的需求类型：提交到门户的合作申请（portal_cooperation_apply），
 * 编码沿用门户字典，园区版运营后台「服务与合作申请」里处理；内容前面带「[AI 平台]」便于区分来源。
 */
export const platformCoopTypes = [
  { value: '17', label: 'Token 采购 / 充值', placeholder: '例如：团队 20 人日常使用，预计每月用量、是否需要发票' },
  { value: '8', label: 'AI 办公批量开通 / 培训', placeholder: '例如：50 人团队想统一开通某款 AI 办公产品，并安排一次上手培训' },
  { value: '2', label: '渠道与推广合作', placeholder: '例如：我们是某园区 / 服务商，想推广平台产品并分成' },
  { value: '7', label: '其他问题', placeholder: '请描述你的需求' }
];

export const PLATFORM_TAG = '[AI 平台]';

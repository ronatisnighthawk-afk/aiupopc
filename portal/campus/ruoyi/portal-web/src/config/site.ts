/**
 * 站点配置：名称、介绍、成长路径、联系方式、模型 API 接口地址等。
 * 改完重新构建门户镜像即可。接口地址可在构建时用 .env.production.local 覆盖。
 */
const env = import.meta.env;

/** 单点登录的去向 */
export interface SsoTarget {
  name: string;
  url: string;
  callback: string;
  withTarget?: boolean;
}

export const site = {
  name: 'AIupOPC 校园社区',
  /** 页头分两行展示 */
  nameLines: ['AIupOPC 校园社区', '大学生 AI 创业社区'],
  slogan: '用 AI，一个人也能是一家公司',
  description:
    '面向高校学生的 AI 创业社区：学会 AI 工具、做出自己的作品、接到真实任务、参加挑战赛，一步步从学生成长为 OPC 超级个体。',
  /** AI 办公专区（/office）：办公智能体了解、试用与采购咨询 */
  office: {
    kicker: 'AI 办公',
    title: 'AI 办公',
    desc: '主流 AI 办公智能体一站了解：学生团队、社团和创业项目可以申请试用，学校和学院可以咨询采购与培训，把写方案、做表格、整理资料交给 AI。',
    orgLabel: '学校 / 团队',
    orgPlaceholder: '如：某某大学某某学院、某某创业团队'
  },
  /** 首页展示的成长路径 */
  journey: [
    { step: '学', title: '学习地图', desc: '从认知到变现，三阶段带你入门 OPC' },
    { step: '练', title: 'AI 工具箱', desc: '学生认证后领额度，模型、视频随便练' },
    { step: '赛', title: '挑战赛', desc: '命题创作，拿奖金，作品直接进作品集' },
    { step: '接', title: '任务广场', desc: '接企业和老师发布的真实任务，挣第一笔钱' },
    { step: '创', title: '成为 OPC', desc: '注册一人公司，把手艺变成事业' }
  ],
  /** 赛道：内容、任务、比赛都按赛道归类 */
  tracks: [
    { key: 'campus', name: 'AI+校园生活', desc: '校园服务、社团运营、学习工具', icon: 'agent' },
    { key: 'city', name: 'AI+数字城市', desc: '政务服务、城市数据、智慧交通', icon: 'compute' },
    { key: 'culture', name: 'AI+文旅非遗', desc: '城市文旅、非遗文创、内容创作', icon: 'model' },
    { key: 'business', name: 'AI+商业变现', desc: '电商、营销、私域，做出第一笔收入', icon: 'help' }
  ],
  contact: {
    /** 留空则不展示 */
    address: '',
    email: '',
    phone: ''
  },
  /** 网站底部展示的备案号（按部署域名在构建时用 VITE_APP_ICP 设置），设成空字符串则不展示 */
  icp: env.VITE_APP_ICP ?? '冀ICP备2026006567号-2',
  /** OpenAI 兼容接口地址，展示给开发者 */
  apiBaseUrl: env.VITE_APP_API_BASE_URL || 'http://localhost:3000/v1',
  /** AIGC 创作台（用社区账号单点登录） */
  studioUrl: env.VITE_APP_STUDIO_URL || '',
  /**
   * AIupOPC Token 超市（api 站点的用户控制台）：自己建 Key、看用量、在线体验、看余额。
   * 统一认证下走账号中心（公共 AI 平台）的一键进入页 /oauth/start（没登录先登录平台）；本门户账号模式（AUTH_MODE=local）
   * 去 Token 超市登录页。构建时可用 VITE_APP_TOKEN_CONSOLE_URL 覆盖
   */
  tokenConsoleUrl:
    env.VITE_APP_TOKEN_CONSOLE_URL ||
    (env.VITE_APP_AUTH_CENTRAL_URL
      ? `${env.VITE_APP_AUTH_CENTRAL_URL.replace(/\/$/, '')}/oauth/start`
      : `${(env.VITE_APP_API_BASE_URL || 'http://localhost:3000/v1').replace(/\/v1\/?$/, '')}/login`),
  /** 算力超市、智能体广场页头说明 */
  computeDesc:
    '智算资源产品化上架，明示卡数、显存、存储与最短租期，按月明码标价，覆盖大模型训练、微调与推理部署。在线提交申请，审核后联系开通。',
  agentsDesc: '聚合财税、办公、营销、研发等场景的行业智能体，无需开发即可点击对话使用，为就业创业人群提供场景化 AI 能力。',
  /** 统一认证：账号中心（公共 AI 平台）地址；设了就把登录、注册、找回密码交给它（见 router 与 utils/central.ts） */
  authCentralUrl: (env.VITE_APP_AUTH_CENTRAL_URL || '').replace(/\/$/, ''),
  /** 本门户在账号中心的名称（park / edu），也是平台签票据时的去向 */
  authClient: env.VITE_APP_AUTH_CLIENT || '',
  /** 单点登录能进入的站点（/sso?target= 的值）：callback 是对方接票据的地址；withTarget 的票据只能由对方换取 */
  ssoTargets: {
    studio: { name: 'AIGC 创作台', url: env.VITE_APP_STUDIO_URL || '', callback: '/auth/callback' }
  } as Record<string, SsoTarget>,
  copyright: '© 2026 AIupOPC 校园社区'
};

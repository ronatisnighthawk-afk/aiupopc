/**
 * 站点配置：品牌、平台能力、入驻权益、服务目录、联系方式、各子系统地址。
 * 卖给不同园区时主要改这个文件和 logo，改完重新构建门户镜像即可。
 * 子系统地址可在构建时用 .env.production.local 覆盖（部署脚本按域名生成）。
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
  name: 'AIupOPC 社区',
  /** 页头分两行展示 */
  nameLines: ['AIupOPC 社区', 'AI+OPC 社区综合服务平台'],
  slogan: '订单驱动 · AI 赋能 · 让每个超级个体长成一家公司',
  description:
    '面向园区与地方政府的 AI+OPC 社区综合服务平台：统一服务入口、产业供需对接、AI 能力与 Token 资源、算力券与模型券闭环、运营监测驾驶舱，帮助 OPC 社区从“建起来”到“跑起来”。',

  /** 登录、注册页左侧的介绍（独立平台 src/platform/site.ts 会换成自己的） */
  auth: {
    loginTitle: '让每个超级个体长成一家公司',
    loginPoints: [
      '入驻即享算力券、模型券与企业服务',
      '供需大厅承接真实订单，履约全程留痕',
      '模型 API、模型广场、算力超市、智能体广场一站获取'
    ],
    registerTitle: '开启 AI 时代的创业之路',
    registerPoints: ['申请入驻、承接需求、办理服务，进度随时可查', '获取 API Key，调用模型广场的全部大模型']
  },

  /** 模型广场页说明 */
  modelsDesc: '汇聚主流大模型 API 服务，统一接入、统一计价、统一调用。注册一个账号即可调用全部模型，入驻 OPC 可用模型券抵扣。',

  /** AI 办公专区（/office）：办公智能体选型、试用、开通与培训 */
  office: {
    kicker: 'AI 办公',
    title: 'AI 办公',
    desc: '精选主流 AI 办公智能体，帮园区企业和 OPC 团队选型、试用、开通与培训，把文档、表格、运营这些日常工作交给 AI。',
    orgLabel: '企业名称',
    orgPlaceholder: '请输入企业或团队全称'
  },

  /** 首页「平台能力」：对应六个子系统 */
  capabilities: [
    { icon: 'home', title: '综合服务门户', desc: '入驻、政策、服务、活动、AI 工具统一入口，创业者一站办结。', to: '/services' },
    { icon: 'link', title: '产业供需对接', desc: '企业需求、内容任务、电商服务、货盘与场景在线发布，撮合到履约全程留痕。', to: '/market' },
    { icon: 'model', title: 'AI 能力中心', desc: '主流大模型、智能体与 AIGC 创作工具一个账号调用，按量计费、统一管理。', to: '/models' },
    { icon: 'money', title: 'Token 与券补闭环', desc: '算力券、模型券申领、发放、抵扣、核销、对账全流程，政策资金看得见、管得住。', to: '/developer' },
    { icon: 'building', title: '社区经营管理', desc: '入驻审核、主体台账、服务与订单、内容与活动，运营方标准化管理。', to: '/about' },
    { icon: 'data', title: '运营监测驾驶舱', desc: '入驻、订单、资源消耗、政策兑现、产业成效一屏可视，支撑考核与验收。', to: '/about' }
  ],

  /** 入驻权益 */
  benefits: [
    { icon: 'compute', title: '算力与 Token 补贴', desc: '按政策申领算力券、模型券，主流模型统一调用，降低 AI 生产成本。' },
    { icon: 'job', title: '真实订单对接', desc: '园区企业与产业方的真实需求定向推送，帮新入驻团队度过冷启动。' },
    { icon: 'building', title: '空间与注册', desc: '线下工位或集群注册地址，代办一人公司注册，拎包即可开工。' },
    { icon: 'policy', title: '工商财税法务', desc: '代账、税务申报、法律咨询、知识产权，非核心事务交给服务商。' },
    { icon: 'users', title: '培训与活动', desc: 'AI 工具实训、产业对接会、创业赛事常态化开展。' },
    { icon: 'flag', title: '政策申报', desc: '匹配可申报的创业补贴与人才政策，指导材料准备与申报。' }
  ],

  /** 入驻流程 */
  settleSteps: [
    { title: '在线申请', desc: '填写主体与项目信息，选择入驻方式' },
    { title: '资格审核', desc: '运营方 1—3 个工作日完成审核' },
    { title: '签约开通', desc: '签订入驻协议，开通平台权益与额度' },
    { title: '承接订单', desc: '进入供需大厅接单，持续获得服务' }
  ],

  /** 服务大厅的服务目录；value 对应合作申请的类型 */
  services: [
    { value: '11', icon: 'building', title: '工商注册', desc: '一人有限公司、个体工商户注册代办，提供集群注册地址。' },
    { value: '12', icon: 'money', title: '财税代账', desc: '代理记账、纳税申报、发票管理，零申报也不漏。' },
    { value: '13', icon: 'shield', title: '法律咨询', desc: '合同审查、用工合规、纠纷咨询，按次或包年服务。' },
    { value: '14', icon: 'bulb', title: '知识产权', desc: '商标、软件著作权、专利申请与布局。' },
    { value: '15', icon: 'link', title: '融资对接', desc: '对接天使投资、产业基金与银行信贷产品。' },
    { value: '16', icon: 'home', title: '空间工位', desc: '开放工位、独立工位、会议室与路演厅预约。' },
    { value: '17', icon: 'compute', title: '算力与模型', desc: 'GPU 算力租用、模型 Token 资源，可抵扣算力券与模型券。' },
    { value: '18', icon: 'users', title: '人才招聘', desc: '发布用人需求，对接院校与灵活用工人才。' }
  ],

  /** 赛道：内容、需求和活动都按赛道归类 */
  tracks: [
    { key: 'ecom', name: 'AI+电商营销', desc: '商品图文、短视频、直播脚本、智能客服', icon: 'job' },
    { key: 'content', name: 'AI+数字内容', desc: '短剧漫剧、品牌短片、文创文旅内容', icon: 'bulb' },
    { key: 'dev', name: 'AI 应用开发', desc: '智能体、小程序、企业 AI 工具与集成', icon: 'model' },
    { key: 'industry', name: 'AI+产业升级', desc: '制造、农业、物流、医疗等场景智能化', icon: 'compute' }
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
  /** AIGC 创作平台 */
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
  /** 个人中心「Token 与 API」里的余额说明 */
  tokenNote: '账号由平台自动开通，AIGC 创作和模型 API 调用共用这份余额；入驻 OPC 的模型券会直接充到这里。令牌请勿泄露，不要写进前端代码。',
  /** 算力超市、智能体广场页头说明（公共 AI 平台另有说法，见 platform/site.ts） */
  computeDesc:
    '智算资源产品化上架，明示卡数、显存、存储与最短租期，按月明码标价，覆盖大模型训练、微调与推理部署。在线提交申请，审核后联系开通。',
  agentsDesc: '聚合财税、办公、营销、研发等场景的行业智能体，无需开发即可点击对话使用，为就业创业人群提供场景化 AI 能力。',
  /** 统一认证：账号中心（公共 AI 平台）地址；设了就把登录、注册、找回密码交给它（见 router 与 utils/central.ts） */
  authCentralUrl: (env.VITE_APP_AUTH_CENTRAL_URL || '').replace(/\/$/, ''),
  /** 本门户在账号中心的名称（park / edu），也是平台签票据时的去向 */
  authClient: env.VITE_APP_AUTH_CLIENT || '',
  /** 单点登录能进入的站点（/sso?target= 的值）：callback 是对方接票据的地址；withTarget 的票据只能由对方换取 */
  ssoTargets: {
    studio: { name: 'AIGC 创作平台', url: env.VITE_APP_STUDIO_URL || '', callback: '/auth/callback' }
  } as Record<string, SsoTarget>,
  copyright: '© 2026 AIupOPC 社区',
  /** 演示环境提示条，留空则不展示（构建时用 VITE_APP_DEMO_NOTICE 设置） */
  demoNotice: env.VITE_APP_DEMO_NOTICE || ''
};

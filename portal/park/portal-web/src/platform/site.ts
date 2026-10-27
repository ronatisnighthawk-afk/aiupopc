/**
 * 独立平台（ai.aiupopc.cn）的站点配置：在门户配置的基础上换品牌和文案。
 * 平台构建时，共用页面里的 `@/config/site` 会被换成这个文件（见 vite.platform.config.ts），
 * 所以这里必须保留门户配置的全部字段；这里按相对路径引入门户配置，不受替换影响。
 */
import { site as portalSite } from '../config/site';

const env = import.meta.env;

export const site = {
  ...portalSite,
  name: 'AIupOPC AI 平台',
  nameLines: ['AIupOPC AI 平台', 'AI 办公 · Token 超市 · 算力 · 智能体 · AIGC'],
  slogan: 'AI 办公、Token 超市、算力、智能体、AIGC 创作与企业采购，一个账号全搞定',
  description:
    '精选主流 AI 办公智能体，提供选型咨询、试用开通与培训落地；Token 超市统一调用国产大模型；算力超市按需申请训练与推理算力；智能体广场开箱即用；AIGC 创作台做视频与图片。企业可对公采购。',
  /** 平台自己就是账号中心：登录注册在本站完成 */
  authCentralUrl: '',
  authClient: '',
  /** 单点登录：AIGC 创作台，以及统一认证下的两个门户（票据只能由对应门户换取） */
  ssoTargets: {
    ...portalSite.ssoTargets,
    park: { name: 'AIupOPC 园区社区', url: env.VITE_APP_PARK_URL || 'https://park.aiupopc.cn', callback: '/auth/platform', withTarget: true },
    edu: { name: 'AIupOPC 校园社区', url: env.VITE_APP_EDU_URL || 'https://edu.aiupopc.cn', callback: '/auth/platform', withTarget: true }
  },
  tokenNote: '账号由平台自动开通，模型调用和 AIGC 创作共用这份余额（先扣券、后扣余额），兑换码充值在「钱包与券」。令牌请勿泄露，不要写进前端代码。',
  computeDesc:
    '训练、微调与推理部署所需的 GPU 与国产算力，明示卡数、显存、存储与最短租期。登录后在线提交申请，运营确认方案后开通，进度可在个人中心查看。',
  agentsDesc: '覆盖办公、营销、研发、财税、政务等场景的智能体，无需开发即可使用；更多智能体陆续上线。',
  /** 平台自己就是登录方：一键进入 Token 超市（OIDC，见 platform/oidc.ts） */
  tokenConsoleUrl: '/oauth/start',
  /** 平台展示的都是真实产品和模型，不显示门户的演示环境提示 */
  demoNotice: '',

  auth: {
    loginTitle: 'AI 办公、Token 超市、算力与智能体，一个账号全搞定',
    loginPoints: ['AI 办公产品选型、试用与开通协助', 'Token 超市：一个令牌调用国产主流大模型，按量计费', '算力申请、智能体与 AIGC 创作，同一个账号和余额'],
    registerTitle: '用 AI 提升团队效率',
    registerPoints: ['申请 AI 办公产品试用，顾问协助开通与培训', '获取 API Key，调用平台接入的全部大模型']
  },

  modelsDesc: '平台接入的大模型与单价：兼容 OpenAI 接口，一个令牌统一调用，按实际用量计费；分档计价的模型显示最低档价格。',

  office: {
    kicker: 'AI 办公',
    title: 'AI 办公',
    desc: '精选主流 AI 办公智能体：写文档、做表格、整理资料、电商运营都能交给 AI。我们协助企业选型、申请试用、开通企业版，并提供上手培训。',
    orgLabel: '企业 / 单位名称',
    orgPlaceholder: '请输入企业、学校或团队名称'
  },

  /** 解决方案：面向园区与学校的社区平台 */
  solutions: [
    {
      title: '园区 / 政府版',
      desc: '面向园区与地方政府的 AI+OPC 社区综合服务平台：入驻、供需对接、算力券与模型券、运营驾驶舱。',
      url: env.VITE_APP_PARK_URL || 'https://park.aiupopc.cn'
    },
    {
      title: '校园版',
      desc: '面向高校的大学生 AI 创业社区：学 AI 工具、做作品、接任务、参加挑战赛。',
      url: env.VITE_APP_EDU_URL || 'https://edu.aiupopc.cn'
    }
  ]
};

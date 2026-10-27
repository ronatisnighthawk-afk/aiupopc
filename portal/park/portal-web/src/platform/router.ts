import { createRouter, createWebHistory } from 'vue-router';
import { site } from '@/config/site';
import { isLoggedIn } from '@/store/user';
import { captureRef } from '@/utils/promo';

/** 独立平台的路由：首页与六项能力（AI 办公、Token 超市、算力超市、智能体、AIGC 创作、企业采购）、账号相关；页面大多与门户共用 */
const router = createRouter({
  history: createWebHistory(),
  scrollBehavior: to => (to.hash ? { el: to.hash, top: 80 } : { top: 0 }),
  routes: [
    { path: '/', name: 'home', component: () => import('./views/Home.vue'), meta: { title: '' } },
    { path: '/office', name: 'office', component: () => import('@/views/Office.vue'), meta: { title: 'AI 办公' } },
    { path: '/office/:id', name: 'office-detail', component: () => import('@/views/OfficeDetail.vue'), meta: { title: 'AI 办公' } },
    { path: '/models', name: 'models', component: () => import('./views/ModelApi.vue'), meta: { title: 'Token 超市' } },
    // 算力超市、智能体广场：目录三站共用，在 ai-ops 维护
    // Token 超市的工具接入文档（Cherry Studio、Claude Code、Codex 等），内容在 docs.ts
    { path: '/docs', name: 'docs', component: () => import('./views/Docs.vue'), meta: { title: '接入文档' } },
    { path: '/docs/:id', name: 'doc', component: () => import('./views/Docs.vue'), meta: { title: '接入文档' } },
    { path: '/compute', name: 'compute', component: () => import('@/views/Compute.vue'), meta: { title: '算力超市' } },
    { path: '/agents', name: 'agents', component: () => import('@/views/Agents.vue'), meta: { title: '智能体' } },
    { path: '/agents/:id', name: 'agent-run', component: () => import('@/views/AgentRun.vue'), meta: { title: '智能体' } },
    // 原「Token 超市」页已并入「模型 API」
    { path: '/developer', redirect: '/models' },
    { path: '/contact', name: 'contact', component: () => import('./views/Contact.vue'), meta: { title: '联系我们' } },
    { path: '/login', name: 'login', component: () => import('@/views/Login.vue'), meta: { title: '登录', bare: true } },
    { path: '/register', name: 'register', component: () => import('@/views/Register.vue'), meta: { title: '注册', bare: true } },
    { path: '/reset-password', name: 'reset-password', component: () => import('@/views/ResetPassword.vue'), meta: { title: '找回密码', bare: true } },
    { path: '/agreement', name: 'agreement', component: () => import('@/views/Legal.vue'), props: { kind: 'agreement' }, meta: { title: '用户服务协议' } },
    { path: '/privacy', name: 'privacy', component: () => import('@/views/Legal.vue'), props: { kind: 'privacy' }, meta: { title: '隐私政策' } },
    { path: '/user', name: 'user', component: () => import('./views/User.vue'), meta: { title: '个人中心', auth: true } },
    // 进入 AIGC 创作台：签发一次性票据后跳到 AIGC（VITE_APP_STUDIO_URL），AIGC 用 AI 平台账号单点登录
    { path: '/sso', name: 'sso', component: () => import('@/views/SsoBridge.vue'), meta: { title: '正在进入', auth: true } },
    // Token 超市（new-api）用 AI 平台账号登录：授权页（new-api 登录页发起）与一键进入（平台按钮发起），见 oidc.ts
    { path: '/oauth/authorize', name: 'oauth-authorize', component: () => import('./views/OAuthAuthorize.vue'), meta: { title: '登录 Token 超市', auth: true } },
    { path: '/oauth/start', name: 'oauth-start', component: () => import('./views/OAuthStart.vue'), meta: { title: '进入 Token 超市', auth: true } },
    // 协议页里「联系我们」指向门户的合作页，平台用自己的联系页
    { path: '/cooperation', redirect: '/contact' },
    { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('@/views/NotFound.vue'), meta: { title: '页面不存在' } }
  ]
});

router.beforeEach(to => {
  if (to.meta.auth && !isLoggedIn()) {
    return { path: '/login', query: { redirect: to.fullPath } };
  }
  return true;
});

router.afterEach(to => {
  document.title = to.meta.title ? `${to.meta.title} - ${site.name}` : `${site.name} · ${site.slogan}`;
  // 推广链接（?ref=渠道编码）：记下来源，之后的点击和咨询按渠道统计
  if (to.query.ref) {
    captureRef(to.query.ref, to.path);
  }
});

export default router;

import { createRouter, createWebHistory } from 'vue-router';
import { site } from '@/config/site';
import { isLoggedIn } from '@/store/user';
import { centralAuthUrl } from '@/utils/central';
import { captureRef } from '@/utils/promo';

const ContentList = () => import('@/views/ContentList.vue');

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    { path: '/', name: 'home', component: () => import('@/views/Home.vue'), meta: { title: '首页' } },
    { path: '/services', name: 'services', component: () => import('@/views/Services.vue'), meta: { title: '服务大厅' } },
    {
      path: '/policy',
      name: 'policy',
      component: ContentList,
      props: { channel: 'policy' },
      meta: { title: '政策服务' }
    },
    {
      path: '/activities',
      name: 'activities',
      component: ContentList,
      props: { channel: 'activities' },
      meta: { title: '活动培训' }
    },
    { path: '/cases', name: 'cases', component: ContentList, props: { channel: 'cases' }, meta: { title: '成果案例' } },
    {
      path: '/notices',
      name: 'notices',
      component: ContentList,
      props: { channel: 'notices' },
      meta: { title: '通知公告' }
    },
    { path: '/market', name: 'market', component: () => import('@/views/Jobs.vue'), meta: { title: '供需大厅' } },
    {
      path: '/market/:id',
      name: 'market-detail',
      component: () => import('@/views/JobDetail.vue'),
      meta: { title: '需求详情' }
    },
    { path: '/settle', name: 'settle', component: () => import('@/views/Settle.vue'), meta: { title: 'OPC 入驻' } },
    {
      path: '/cooperation',
      name: 'cooperation',
      component: () => import('@/views/Cooperation.vue'),
      meta: { title: '社区共建' }
    },
    { path: '/about', name: 'about', component: () => import('@/views/About.vue'), meta: { title: '关于平台' } },
    { path: '/developer', name: 'developer', component: () => import('@/views/Developer.vue'), meta: { title: '模型 API' } },
    { path: '/models', name: 'models', component: () => import('@/views/Models.vue'), meta: { title: '模型广场' } },
    { path: '/agents', name: 'agents', component: () => import('@/views/Agents.vue'), meta: { title: '智能体广场' } },
    {
      path: '/agents/:id',
      name: 'agent-run',
      component: () => import('@/views/AgentRun.vue'),
      meta: { title: '智能体体验', hideFooter: true }
    },
    { path: '/compute', name: 'compute', component: () => import('@/views/Compute.vue'), meta: { title: '算力超市' } },
    { path: '/office', name: 'office', component: () => import('@/views/Office.vue'), meta: { title: 'AI 办公' } },
    {
      path: '/office/:id',
      name: 'office-detail',
      component: () => import('@/views/OfficeDetail.vue'),
      meta: { title: 'AI 办公' }
    },
    { path: '/news', name: 'news', component: () => import('@/views/News.vue'), meta: { title: '资讯中心' } },
    { path: '/news/:id', name: 'news-detail', component: () => import('@/views/NewsDetail.vue'), meta: { title: '资讯详情' } },
    { path: '/login', name: 'login', component: () => import('@/views/Login.vue'), meta: { title: '登录', bare: true } },
    { path: '/register', name: 'register', component: () => import('@/views/Register.vue'), meta: { title: '注册', bare: true } },
    { path: '/reset-password', name: 'reset-password', component: () => import('@/views/ResetPassword.vue'), meta: { title: '找回密码', bare: true } },
    { path: '/agreement', name: 'agreement', component: () => import('@/views/Legal.vue'), props: { kind: 'agreement' }, meta: { title: '用户服务协议' } },
    { path: '/privacy', name: 'privacy', component: () => import('@/views/Legal.vue'), props: { kind: 'privacy' }, meta: { title: '隐私政策' } },
    { path: '/works', name: 'works', component: () => import('@/views/Works.vue'), meta: { title: '作品展厅' } },
    { path: '/works/:id', name: 'work-detail', component: () => import('@/views/WorkDetail.vue'), meta: { title: '作品详情' } },
    { path: '/u/:id', name: 'member', component: () => import('@/views/Member.vue'), meta: { title: 'OPC 主页' } },
    {
      path: '/portfolio',
      name: 'portfolio',
      component: () => import('@/views/MyPortfolio.vue'),
      meta: { title: '能力主页与作品', auth: true }
    },
    { path: '/user', name: 'user', component: () => import('@/views/UserCenter.vue'), meta: { title: '个人中心', auth: true } },
    // 统一认证回调：账号中心签发的一次性票据带到这里换成本站登录状态
    { path: '/auth/platform', name: 'auth-platform', component: () => import('@/views/PlatformLogin.vue'), meta: { title: '正在登录', bare: true } },
    { path: '/sso', name: 'sso', component: () => import('@/views/SsoBridge.vue'), meta: { title: '正在进入', auth: true } },
    // 旧地址兼容
    { path: '/jobs', redirect: to => ({ path: '/market', query: to.query }) },
    { path: '/jobs/:id', redirect: to => `/market/${to.params.id}` },
    { path: '/opc', redirect: '/settle' },
    { path: '/student-verify', redirect: '/settle' },
    { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('@/views/NotFound.vue'), meta: { title: '页面不存在' } }
  ]
});

/** 统一认证下交给账号中心（公共 AI 平台）的页面 */
const CENTRAL_PAGES = ['login', 'register', 'reset-password'];

router.beforeEach(to => {
  if (site.authCentralUrl && CENTRAL_PAGES.includes(String(to.name))) {
    window.location.href = centralAuthUrl(String(to.name), to.query.redirect);
    return false;
  }
  if (to.meta.auth && !isLoggedIn()) {
    return { path: '/login', query: { redirect: to.fullPath } };
  }
  return true;
});

router.afterEach(to => {
  document.title = to.meta.title ? `${to.meta.title} - ${site.name}` : site.name;
  // 推广链接（?ref=渠道编码）：记下来源，之后的点击和咨询按渠道统计
  if (to.query.ref) {
    captureRef(to.query.ref, to.path);
  }
});

export default router;

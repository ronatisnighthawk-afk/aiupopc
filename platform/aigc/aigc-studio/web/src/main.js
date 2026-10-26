import { createApp } from 'vue';
import { createRouter, createWebHistory } from 'vue-router';
import App from './App.vue';
import './styles.css';

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    { path: '/', name: 'gallery', component: () => import('./views/Gallery.vue'), meta: { title: '灵感广场' } },
    { path: '/create', name: 'create', component: () => import('./views/Create.vue'), meta: { title: '视频生成', auth: true } },
    { path: '/works', name: 'works', component: () => import('./views/Works.vue'), meta: { title: '我的作品', auth: true } },
    { path: '/storyboard', name: 'storyboards', component: () => import('./views/Storyboards.vue'), meta: { title: '分镜创作', auth: true } },
    { path: '/storyboard/:id', name: 'storyboard', component: () => import('./views/StoryboardEdit.vue'), meta: { title: '分镜创作', auth: true } },
    { path: '/assets', name: 'assets', component: () => import('./views/Assets.vue'), meta: { title: '素材库', auth: true } },
    { path: '/usage', name: 'usage', component: () => import('./views/Usage.vue'), meta: { title: '消耗记录', auth: true } },
    { path: '/review', name: 'review', component: () => import('./views/Review.vue'), meta: { title: '作品审核', auth: true } },
    // 公开作品页：审核通过的作品，门户作品展厅里的「打开作品」链到这里
    { path: '/work/:id', name: 'work', component: () => import('./views/WorkView.vue'), meta: { title: '作品' } },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
});

router.afterEach(to => {
  document.title = `${to.meta.title || 'AIGC 创作平台'} · AIupOPC AIGC 创作平台`;
});

createApp(App).use(router).mount('#app');

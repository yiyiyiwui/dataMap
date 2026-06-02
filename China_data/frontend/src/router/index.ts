import { createRouter, createWebHistory } from 'vue-router';
import { useAuthStore } from '@/stores/auth';

const routes = [
  // ============ 前台:顶部 Tab 切换 ============
  {
    path: '/',
    component: () => import('@/layouts/FrontLayout.vue'),
    children: [
      { path: '',                  name: 'home',     component: () => import('@/views/front/HomeView.vue'),              meta: { tab: 'home',     title: '首页' } },
      { path: 'country-structure', name: 'country',  component: () => import('@/views/front/CountryStructureView.vue'),  meta: { tab: 'country',  title: '架构' } },
      { path: 'ranking',           name: 'ranking',  component: () => import('@/views/front/RankingView.vue'),           meta: { tab: 'ranking',  title: '排行榜' } },
      { path: 'history',           name: 'history',  component: () => import('@/views/front/HistoryView.vue'),           meta: { tab: 'history',  title: '历史沿革' } }
    ]
  },

  // ============ 后台:独立 URL,不在前台 Tab 中显露 ============
  { path: '/admin/login', name: 'admin-login', component: () => import('@/views/admin/LoginView.vue') },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { auth: true },
    children: [
      { path: '',          redirect: '/admin/dashboard' },
      { path: 'dashboard', name: 'admin-dashboard', component: () => import('@/views/admin/DashboardView.vue'),  meta: { title: '概览' } },
      { path: 'nodes',     name: 'admin-nodes',     component: () => import('@/views/admin/NodeMgmtView.vue'),   meta: { title: '区域节点' } },
      { path: 'org',       name: 'admin-org',       component: () => import('@/views/admin/OrgMgmtView.vue'),    meta: { title: '组织架构' } },
      { path: 'ranking',   name: 'admin-ranking',   component: () => import('@/views/admin/RankingMgmtView.vue'),meta: { title: '排行榜' } },
      { path: 'history',   name: 'admin-history',   component: () => import('@/views/admin/HistoryMgmtView.vue'),meta: { title: '历史沿革' } }
    ]
  },

  { path: '/:pathMatch(.*)*', redirect: '/' }
];

const router = createRouter({
  history: createWebHistory(),
  routes
});

router.beforeEach((to, _from, next) => {
  if (to.matched.some(r => r.meta?.auth)) {
    const auth = useAuthStore();
    if (!auth.token) return next({ path: '/admin/login', query: { redirect: to.fullPath } });
  }
  next();
});

export default router;

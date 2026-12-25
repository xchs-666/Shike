import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router';
import { useAuthStore } from '@/stores/auth';

declare module 'vue-router' {
  interface RouteMeta {
    title?: string;
    public?: boolean;
  }
}

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { title: '登录', public: true },
  },
  {
    path: '/',
    component: () => import('@/layouts/Layout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/dashboard/DashboardView.vue'),
        meta: { title: '仪表盘' },
      },
      {
        path: 'users',
        name: 'users',
        component: () => import('@/views/users/UsersView.vue'),
        meta: { title: '用户管理' },
      },
      {
        path: 'operation-logs',
        name: 'operation-logs',
        component: () => import('@/views/operation-logs/OperationLogsView.vue'),
        meta: { title: '操作日志' },
      },
      {
        path: 'stats',
        name: 'stats',
        component: () => import('@/views/stats/StatsView.vue'),
        meta: { title: '统计分类' },
      },
      {
        path: 'configs',
        name: 'configs',
        component: () => import('@/views/configs/ConfigsView.vue'),
        meta: { title: '网络配置' },
      },
      {
        path: 'feedback',
        name: 'feedback',
        component: () => import('@/views/feedback/FeedbackView.vue'),
        meta: { title: '用户反馈' },
      },
      {
        path: 'changelogs',
        name: 'changelogs',
        component: () => import('@/views/changelogs/ChangelogsView.vue'),
        meta: { title: '更新日志' },
      },
    ],
  },
  {
    path: '/forbidden',
    name: 'forbidden',
    component: () => import('@/views/ForbiddenView.vue'),
    meta: { title: '无权限' },
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard',
  },
];

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
});

router.beforeEach((to) => {
  const auth = useAuthStore();
  if (to.name === 'login') {
    if (auth.isLoggedIn && auth.isAdmin) {
      return { path: '/dashboard' };
    }
    return true;
  }
  if (to.name === 'forbidden') {
    return true;
  }
  if (!auth.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } };
  }
  if (!auth.isAdmin) {
    return { path: '/forbidden' };
  }
  return true;
});

router.afterEach((to) => {
  const title = to.meta.title;
  document.title = title ? `${title} - 食刻管理后台` : '食刻管理后台';
});

export default router;

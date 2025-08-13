import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import My from '../views/My.vue'
import Admin from '../views/Admin.vue'
import ActivityCenter from '../views/ActivityCenter.vue'
import ActivityDetail from '../views/ActivityDetail.vue'
import BecomeVolunteerView from '../views/BecomeVolunteerView.vue'
import NotificationPage from '../views/NotificationPage.vue'
import MyActivities from '../views/MyActivities.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      redirect: '/map',
      meta: { requiresAuth: false } //不用login的
    },
    {
      path: '/login',
      name: 'login',
      component: Login,
      meta: { requiresAuth: false } //不用login的
    },
    {
      path: '/my',
      name: 'my',
      component: My
    },
    {
      path: '/admin',
      name: 'admin',
      component: Admin,
      meta: { requiresAuth: true, requiresAdmin: true }
    },
    {
      path: '/activity',
      name: 'activity',
      component: ActivityCenter,
      meta: { requiresAuth: false }
    },
    {
      path: '/activity/:id', //动态参数id, 在组件中用const activityId = route.params.id; 获取
      name: 'activity-detail',
      component: ActivityDetail,
      meta: { requiresAuth: false }
    },
    { // 2. 添加新路由
      path: '/become_volunteer',
      name: 'become-volunteer',
      component: BecomeVolunteerView,
      meta: { requiresAuth: true } // 标记这个页面需要登录
    },
    { // 3. 添加我的活动路由
      path: '/my-activities',
      name: 'my-activities',
      component: MyActivities,
      meta: { requiresAuth: true } // 需要登录才能查看
    },
    { // 3. 添加地图路由
      path: '/map',
      name: 'map',
      component: () => import('../views/MapView.vue'),
      meta: { requiresAuth: false } // 游客也可以查看地图
    },
    { // 4. 添加通知页面路由
      path: '/notice',
      name: 'notice',
      component: NotificationPage,
      meta: { requiresAuth: true } // 需要登录才能查看通知
    },
    { // 5. 添加AI分析器路由
      path: '/ai-analyzer',
      name: 'ai-analyzer',
      component: () => import('../views/AIAnalyzer.vue'),
      meta: { requiresAuth: false } // 游客也可以使用AI分析功能
    },
    { // 6. 添加发布救助路由
      path: '/publish',
      name: 'publish-rescue',
      component: () => import('../views/PublishRescue.vue'),
      meta: { requiresAuth: true } // 需要登录才能发布救助信息
    }
  ],
})

// 全局前置守卫
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token');
  const userInfo = localStorage.getItem('userInfo');

  // 解析用户信息获取角色
  let userRole = null;
  if (userInfo) {
    try {
      const user = JSON.parse(userInfo);
      userRole = user.role;
    } catch (e) {
      console.error('解析用户信息失败:', e);
    }
  }

  // 如果用户已登录
  if (token && userRole) {
    // 管理员用户的特殊处理
    if (userRole === 'ADMIN') {
      // 管理员只能访问 admin
      if (to.path === '/admin') {
        next();
      } else {
        // 管理员试图访问其他页面，重定向到 admin
        next('/admin');
      }
      return;
    }

    // 普通用户的处理
    if (to.path === '/admin') {
      // 普通用户不能访问 admin 页面，重定向到首页
      next('/');
      return;
    }

    // 已登录的普通用户访问登录页面，重定向到首页
    if (to.path === '/login') {
      next('/');
      return;
    }

    // 普通用户访问其他页面，正常通过
    next();
    return;
  }

  // 未登录用户的处理
  if (to.meta.requiresAuth) {
    // 需要登录的页面，重定向到登录页
    next(`/login?redirect=${to.path}`);
  } else {
    // 公开页面，允许访问
    next();
  }
});

export default router

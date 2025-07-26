import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import My from '../views/My.vue'
import Home from '../views/Home.vue'
import Admin from '../views/Admin.vue'
import ActivityCenter from '../views/ActivityCenter.vue'
import ActivityDetail from '../views/ActivityDetail.vue' // 导入新组件
import BecomeVolunteerView from '../views/BecomeVolunteerView.vue' // 1. 导入新组件

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: Home
    },
    {
      path: '/login',
      name: 'login',
      component: Login
    },
    {
      path: '/my',
      name: 'my',
      component: My
    },
    {
      path: '/admin',
      name: 'admin',
      component: Admin
    },
    {
      path: '/activity', // 将路径修改为 /activity
      name: 'activity',   // 将名称修改为 activity
      component: ActivityCenter
    },
    {
      path: '/activity/:id', // 新增详情页路由
      name: 'activity-detail',
      component: ActivityDetail,
      props: true // 自动将路由参数作为props传递给组件
    },
    { // 2. 添加新路由
      path: '/become_volunteer',
      name: 'become-volunteer',
      component: BecomeVolunteerView,
      meta: { requiresAuth: true } // 标记这个页面需要登录
    }
  ],
})

// 全局前置守卫
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')

  // 定义不需要登录即可访问的白名单
  const whiteList = ['/login', '/home', '/activity']

  if (token) {
    // 如果有token
    if (to.path === '/login') {
      // 如果已经登录，还想去登录页，则重定向到首页
      next({ path: '/' })
    } else {
      // 否则，正常放行
      next()
    }
  } else {
    // 如果没有token
    // 检查要去的路径是否是详情页
    const isActivityDetail = /^\/activity\/\d+$/.test(to.path);

    if (whiteList.includes(to.path) || isActivityDetail) {
      // 如果在白名单中，或者是一个活动详情页，则直接放行
      next()
    } else {
      // 检查路由元信息是否需要认证
      if (to.matched.some(record => record.meta.requiresAuth)) {
        // 否则，重定向到登录页，并带上重定向地址
        next(`/login?redirect=${to.path}`)
      } else {
        // 如果不需要认证，则直接放行
        next()
      }
    }
  }
})

export default router
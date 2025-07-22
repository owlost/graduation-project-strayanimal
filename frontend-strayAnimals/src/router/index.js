import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import My from '../views/My.vue'
import Home from '../views/Home.vue'
import Admin from '../views/Admin.vue'
import ActivityCenter from '../views/ActivityCenter.vue'
import ActivityDetail from '../views/ActivityDetail.vue' // 导入新组件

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
    }
  ],
})

export default router
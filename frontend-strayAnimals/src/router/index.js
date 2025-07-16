import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import My from '../views/My.vue'
import Home from '../views/Home.vue'
import Admin from '../views/Admin.vue'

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
    }
  ],
})

export default router
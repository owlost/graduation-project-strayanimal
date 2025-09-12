import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import My from '../views/My.vue'
import Admin from '../views/Admin.vue'
import ActivityCenter from '../views/ActivityCenter.vue'
import ActivityDetail from '../views/ActivityDetail.vue'
import BecomeVolunteerView from '../views/BecomeVolunteerView.vue'
import NotificationPage from '../views/NotificationPage.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      redirect: '/map',
      meta: { requiresAuth: false }
    },
    {
      path: '/login',
      name: 'login',
      component: Login,
      meta: { requiresAuth: false }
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
      path: '/activity/:id', //dynamic parameter id, get in component with const activityId = route.params.id;
      name: 'activity-detail',
      component: ActivityDetail,
      meta: { requiresAuth: false }
    },
    { 
      path: '/become_volunteer',
      name: 'become-volunteer',
      component: BecomeVolunteerView,
      meta: { requiresAuth: true } // needs login
    },
    { 
      path: '/map',
      name: 'map',
      component: () => import('../views/MapView.vue'),
      meta: { requiresAuth: false } 
    },
    { 
      path: '/notice',
      name: 'notice',
      component: NotificationPage,
      meta: { requiresAuth: true } 
    },

    { 
      path: '/publish',
      name: 'publish-rescue',
      component: () => import('../views/PublishRescue.vue'),
      meta: { requiresAuth: true } 
    }
  ],
})

//  beforeEach guard
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token');
  const userInfo = localStorage.getItem('userInfo');

  // get role
  let userRole = null;
  if (userInfo) {
    try {
      const user = JSON.parse(userInfo);
      userRole = user.role;
    } catch (e) {
      console.error('parse failed:', e);
    }
  }

  // if user is logged in
  if (token && userRole) {
    // special handling for admin user
    if (userRole === 'ADMIN') {
      // admin can only access admin
      if (to.path === '/admin') {
        next();
      } else {
        // admin trying to access other page, redirect to admin
        next('/admin');
      }
      return;
    }

    // regular user handling
    if (to.path === '/admin') {
      // regular user can't access admin page, redirect to home
      next('/');
      return;
    }

    // logged in regular user visiting login page, redirect to home
    if (to.path === '/login') {
      next('/');
      return;
    }

    // regular user accessing other page, normal pass
    next();
    return;
  }

  // unlogged user handling
  if (to.meta.requiresAuth) {
    // page needs login redirect to login page
    next(`/login?redirect=${to.path}`);
  } else {
    // public
    next();
  }
});

export default router

<template>
  <div>
    <Login v-if="!isLogin" @login-success="handleLoginSuccess" />
    <Profile v-else @logout="handleLogout" />
    <BottomNav active="my" @navigate="onNavigate" />
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import Login from './Login.vue'
import Profile from './Profile.vue'
import BottomNav from '@/components/BottomNav.vue'
import { logout as authLogout } from '@/utils/authUtils'

const router = useRouter()
const isLogin = ref(!!localStorage.getItem('token'))

const handleLoginSuccess = () => {
  // Login 组件已经处理了用户信息的获取和存储
  const userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')
  
  if (userInfo.role === 'ADMIN') {
    router.push('/admin')
  } else {
    isLogin.value = true
  }
}

const handleLogout = () => {
  // 使用统一的认证工具函数清除登录信息
  authLogout()
  isLogin.value = false
}

</script>

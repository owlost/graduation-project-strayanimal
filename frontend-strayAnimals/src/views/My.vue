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
import axios from 'axios'
import { logout as authLogout } from '@/utils/authUtils'

const router = useRouter()
const isLogin = ref(!!localStorage.getItem('token'))

const handleLoginSuccess = async () => {
  try {
    const token = localStorage.getItem('token')
    if (!token) throw new Error('no token')
    const res = await axios.get('/api/user/me', {
      headers: { Authorization: token }
    })
    if (res.data && res.data.success && res.data.data) {
      // 保存用户信息到localStorage，供路由守卫使用
      localStorage.setItem('userInfo', JSON.stringify(res.data.data))

      if (res.data.data.role === 'ADMIN') {
        router.push('/admin')
      } else {
        isLogin.value = true
      }
    } else {
      isLogin.value = false
    }
  } catch {
    isLogin.value = false
  }
}

const handleLogout = () => {
  // 使用统一的认证工具函数清除登录信息
  authLogout()
  isLogin.value = false
}

</script>

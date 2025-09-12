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
import { logout as authLogout, isLoggedIn, getCurrentUser } from '@/utils/authUtils'

const router = useRouter()
const isLogin = ref(isLoggedIn())

const handleLoginSuccess = () => {
  // Login component already handles user info get and store
  const userInfo = getCurrentUser()

  if (userInfo?.role === 'ADMIN') {
    router.push('/admin')
  } else {
    isLogin.value = true
  }
}

const handleLogout = () => {
  authLogout()
  isLogin.value = false
}

</script>

<template>
  <el-row class="login-container" justify="center" align="middle">
    <el-col :xs="22" :sm="16" :md="10" :lg="8" :xl="6">
      <el-card shadow="always">
        <div class="app-logo">
          <el-space direction="vertical" alignment="center" :size="10">
            <div class="logo-icon">
              <!-- Replace House icon with custom image -->
              <img src="@/assets/corgiPaw.png" alt="Logo" class="custom-logo" />
            </div>

            <el-text tag="h1">Welcome!</el-text>
            <el-text tag="p" type="info">
              unregistered users will be automatically registered
            </el-text>
          </el-space>
        </div>

        <el-form ref="loginFormRef" :model="form" :rules="rules" @submit.prevent="onSubmit" class="login-form">
          <el-form-item prop="phone">
            <el-input v-model="form.phone" placeholder="Plz enter your UK phone number" type="tel" size="large">
              <template #prepend><span class="input-label">Phone</span></template>
            </el-input>
          </el-form-item>

          <el-form-item prop="code">
            <el-input v-model="form.code" placeholder="Please enter verify code" size="large">
              <template #prepend><span class="input-label">Code</span></template>
              <template #append>
                <el-button type="primary" :disabled="countdown > 0" @click="sendCode">
                  {{ countdown > 0 ? `Resend in ${countdown}s` : 'Request code' }}
                </el-button>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item>
            <el-button type="primary" size="large" :loading="loading" @click="onSubmit" style="width: 100%">
              Register / Login
            </el-button>
          </el-form-item>
        </el-form>

        <div class="terms">
          <el-text size="small" tag="p">
            Log in means you agree to the
            <el-link type="primary" href="#" :underline="false">Terms</el-link>
            and
            <el-link type="primary" href="#" :underline="false">Privacy Policy</el-link>
          </el-text>
        </div>
      </el-card>
    </el-col>
  </el-row>
  <BottomNav active="profile" />
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { userApi } from '@/api/user'
import api from '@/api/request';
import { useRouter, useRoute } from 'vue-router' // 1. Import useRouter and useRoute
import BottomNav from '@/components/BottomNav.vue'

const router = useRouter() // 2. Get router instance
const route = useRoute() // 3. Get route instance
const emit = defineEmits(['login-success'])

const loading = ref(false)
const countdown = ref(0)
const loginFormRef = ref()

const form = reactive({
  phone: '',
  code: ''
})

// UK phone number format validation
const validateUKPhone = (rule, value, callback) => {
  if (!value) {
    callback(new Error('Please enter phone number'))
    return
  }
  // UK phone number format: +44 7xxx xxxxxx or 07xxx xxxxxx
  const ukPhoneRegex = /^(\+44|0)7\d{9}$/
  if (!ukPhoneRegex.test(value)) {
    callback(new Error('Please enter valid UK phone number (e.g., +447123456789 or 07123456789)'))
    return
  }
  callback()
}

// Verification code validation
const validateCode = (rule, value, callback) => {
  if (!value) {
    callback(new Error('Please enter verification code!!!!'))
    return
  }
  callback()
}

// Form validation rules
const rules = {
  phone: [
    // Link phone and validation method
    { validator: validateUKPhone, trigger: 'blur' }
  ],
  code: [
    { validator: validateCode, trigger: 'blur' }
  ]
}

// Send verification code
const sendCode = async () => {
  // First validate phone number format
  try {
    await loginFormRef.value.validateField('phone')
  } catch (error) {
    ElMessage.error('Please enter valid phone number first')
    return
  }

  try {
    // Call API
    const result = await userApi.sendCode(form.phone)
    console.log('Send code response:', result)

    if (result.success) {
      ElMessage.success('Verification code sent successfully!')

      // Start countdown
      countdown.value = 60
      // Timer function runs every second (because of the 1000 parameter)
      const timer = setInterval(() => {
        countdown.value--
        // Condition to stop timer
        if (countdown.value <= 0) {
          clearInterval(timer)
        }
      }, 1000)
    } else {
      ElMessage.error(result.message)
    }
  } catch (error) {
    console.error('Send code error:', error)
    ElMessage.error(error.message || 'Network error...')
  }
}

// Submit login
const onSubmit = async () => {
  try {
    // Check if all form fields meet requirements (through rules binding)
    await loginFormRef.value.validate()
  } catch (error) {
    console.log('Form validation failed:', error)
    return
  }

  loading.value = true

  try {
    const result = await userApi.login({
      phoneNumber: form.phone,
      code: form.code
    })

    console.log('登录响应:', result)

    if (result.success) {
      // Save token
      localStorage.setItem('token', result.data)
      // Get user info right away
      try {
        const userRes = await api.get('/user/me')
        if (userRes.success) {
          localStorage.setItem('userInfo', JSON.stringify(userRes.data))
        }
      } catch (error) {
        console.error('Failed to get user info:', error)
      }
      ElMessage.success('Login successful!')

      // 4. Check if there is redirect address in route
      const redirect = route.query.redirect
      if (redirect) {
        router.push(redirect) // If yes, go to redirect address
      } else {
        router.push('/') // Otherwise, go to home page
      }

      // Notify parent component login success
      emit('login-success')
    } else {
      ElMessage.error(result.errorMsg)
    }
  } catch (error) {
    console.error('Login error:', error)
    if (error.message) {
      ElMessage.error(error.message)
    } else {
      ElMessage.error('Network error, please try again')
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container {
  min-height: 100vh;
  background: #F9FAFB;
  padding: 20px;
}

.app-logo {
  text-align: center;
  margin-bottom: 24px;
}

.logo-icon {
  display: inline-flex;
  justify-content: center;
  align-items: center;
  padding: 12px;
}


.custom-logo {
  width: 80px;
  height: 80px;
  object-fit: contain;
}

.login-form {
  margin-bottom: 24px;
}

.terms {
  text-align: center;
}
</style>

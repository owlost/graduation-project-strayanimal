<template>
  <el-row class="login-container" justify="center" align="middle">
    <el-col :xs="22" :sm="16" :md="10" :lg="8" :xl="6">
      <el-card class="login-card" shadow="always">
        <div class="app-logo">
          <el-space direction="vertical" alignment="center" :size="10">
            <div class="logo-icon">
              <!-- 将 House 图标替换为自定义图片 -->
              <img src="@/assets/corgiPaw.png" alt="Logo" class="custom-logo" />
            </div>

            <el-text tag="h1" class="app-title">Welcome!</el-text>
            <el-text tag="p" class="app-subtitle" type="info">
              unregistered users will be automatically registered
            </el-text>
          </el-space>
        </div>

        <el-form
          ref="loginFormRef"
          :model="form"
          :rules="rules"
          @submit.prevent="onSubmit"
          class="login-form"
        >
          <el-form-item prop="phone">
            <el-input
              v-model="form.phone"
              placeholder="Plz enter your UK phone number"
              type="tel"
              size="large"
              class="form-input"
            >
              <template #prepend><span class="input-label">Phone</span></template>
            </el-input>
          </el-form-item>

          <el-form-item prop="code">
            <el-input
              v-model="form.code"
              placeholder="Please enter verify code"
              size="large"
              class="form-input"
            >
              <template #prepend><span class="input-label">Code</span></template>
              <template #append>
                <el-button
                  type="primary"
                  :disabled="countdown > 0"
                  @click="sendCode"
                  class="code-button"
                >
                  {{ countdown > 0 ? `Resend in ${countdown}s` : 'Request code' }}
                </el-button>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              size="large"
              :loading="loading"
              @click="onSubmit"
              class="submit-button"
            >
              Register / Login
            </el-button>
          </el-form-item>
        </el-form>

        <div class="terms">
          <el-text size="small" class="terms-text" tag="p">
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
import { useRouter, useRoute } from 'vue-router' // 1. 导入 useRouter 和 useRoute
import BottomNav from '@/components/BottomNav.vue'

const router = useRouter() // 2. 获取 router 实例
const route = useRoute() // 3. 获取 route 实例
const emit = defineEmits(['login-success'])

const loading = ref(false)
const countdown = ref(0)
const loginFormRef = ref()

const form = reactive({
  phone: '',
  code: ''
})

// 英国手机号格式校验
const validateUKPhone = (rule, value, callback) => {
  if (!value) {
    callback(new Error('Please enter phone number'))
    return
  }
  // 英国手机号格式：+44 7xxx xxxxxx 或 07xxx xxxxxx
  const ukPhoneRegex = /^(\+44|0)7\d{9}$/
  if (!ukPhoneRegex.test(value)) {
    callback(new Error('Please enter valid UK phone number (e.g., +447123456789 or 07123456789)'))
    return
  }
  callback()
}

// 验证码校验
const validateCode = (rule, value, callback) => {
  if (!value) {
    callback(new Error('Please enter verification code!!!!'))
    return
  }
  callback()
}

// 表单验证规则
const rules = {
  phone: [
    //链接phone和验证方式
    { validator: validateUKPhone, trigger: 'blur' }
  ],
  code: [
    { validator: validateCode, trigger: 'blur' }
  ]
}

// 发送验证码
const sendCode = async () => {
  // 先验证手机号格式
  try {
    await loginFormRef.value.validateField('phone')
  } catch (error) {
    ElMessage.error('Please enter valid phone number first')
    return
  }

  try {
    //call api
    const result = await userApi.sendCode(form.phone)
    console.log('发送验证码响应:', result)

    if (result.success) {
      ElMessage.success('Verification code sent successfully!')

      // 开始倒计时
      countdown.value = 60
      //timer函数每秒执行一次(是因为后面那个参数1000)
      const timer = setInterval(() => {
        countdown.value--
        //关闭闹钟的条件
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

// 提交登录
const onSubmit = async () => {
  try {
    // 检查表格里的所有字段是不是符合要求(通过rules里面绑定的规则)
    await loginFormRef.value.validate()
  } catch (error) {
    console.log('表单验证失败:', error)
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
      // 保存token
      localStorage.setItem('token', result.data)
      ElMessage.success('Login successful!')

      // 4. 检查路由中是否有重定向地址
      const redirect = route.query.redirect
      if (redirect) {
        router.push(redirect) // 如果有，则跳转到重定向地址
      } else {
        router.push('/') // 否则，跳转到首页
      }

      // 通知父组件登录成功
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

/* The el-card component handles its own background, border, and shadow.
  We override its default padding to match the original design.
*/
.login-card {
  width: 100%;
  /* Removed background, border-radius, box-shadow */
}

/* Use :deep to target the inner body of the el-card component */
:deep(.el-card__body) {
  padding: 40px 32px;
}

.app-logo {
  text-align: center;
  margin-bottom: 32px;
}

.logo-icon {
  display: inline-flex;
  justify-content: center;
  align-items: center;
  padding: 16px;
}

/* 添加自定义logo的样式 */
.custom-logo {
  width: 80px;
  height: 80px;
  object-fit: contain; /* 保持图片比例 */
}

/* el-text generates its own tags, so styling remains the same */
.app-title {
  font-size: 24px;
  font-weight: 700;
  color: #1F2937;
  margin: 0; /* el-text might not have default margins, which is good */
}

.app-subtitle {
  font-size: 14px;
  color: #6B7280;
  margin: 0;
}

.login-form {
  margin-bottom: 24px;
}


.input-label {
  font-size: 14px;
  font-weight: 500;
  color: #374151;
  min-width: 60px;
  text-align: center;
}

.code-button {
  font-size: 14px;
  font-weight: 500;
  height: 40px;
}

.submit-button {
  width: 100%;
  height: 48px;
  font-size: 16px;
  font-weight: 500;
}

.terms {
  text-align: center;
}

/* Styling el-text and el-link */
.terms-text {
  color: #6B7280;
  line-height: 1.5;
  /* Align items in the line of text vertically */
  display: inline-flex;
  align-items: center;
}

/* You can style el-link directly if needed, but type="primary" is often enough */
.terms .el-link {
  font-size: 12px;
  font-weight: 500;
  margin: 0 4px; /* Add some space around the links */
  position: relative;
  top: -1px; /* Minor vertical alignment adjustment */
}


/* Import fonts - this remains the same */
@import url('https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap');

* {
  font-family: 'Inter', sans-serif;
}

/* Deep selectors for el-input remain the same */
:deep(.el-input-group__prepend),
:deep(.el-input-group__append) {
  background-color: #F9FAFB;
  border-color: #E5E7EB;
}

:deep(.el-input__wrapper) {
  border-color: #E5E7EB;
}

:deep(.el-input__wrapper:hover) {
  border-color: #3B82F6;
}

:deep(.el-input__wrapper.is-focus) {
  border-color: #3B82F6;
  box-shadow: 0 0 0 1px #3B82F6;
}
</style>

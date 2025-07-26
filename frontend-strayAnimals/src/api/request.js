import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

// 基础URL，所有请求都会自动添加这个前缀
const baseURL = '/api'
const instance = axios.create({
  baseURL,
  timeout: 10000 // 请求超时时间
})

// 请求拦截器 -- 为所有请求添加token
instance.interceptors.request.use(
  config => {
    // 在发送请求前做些什么
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `${token}`
    }
    return config
  },
  error => {
    // 对请求错误做些什么
    console.log(error)
    return Promise.reject(error)
  }
)

// 响应拦截器
instance.interceptors.response.use(
  response => {
    // 对响应数据做点什么
    const res = response.data
    // 假设后端接口返回的结构总是 { success: boolean, data: any, errorMsg: string }
    if (res.success) {
      return res
    } else {
      // 如果 success 为 false，说明是业务逻辑错误，直接通过 ElMessage 提示
      ElMessage.error(res.errorMsg || '操作失败')
      return Promise.reject(new Error(res.errorMsg || 'Error'))
    }
  },
  error => {
    // 对响应错误做点什么
    console.error('API Error:', error)

    if (error.response && error.response.status === 401) {
      // 登录状态码，执行退出操作
      ElMessage.error('登录状态已过期，请重新登录')
      localStorage.removeItem('token') // 清除token
      // 跳转到登录页，并携带当前页面路径作为查询参数，方便登录后跳回
      router.push({
        path: '/login',
        query: { redirect: router.currentRoute.value.fullPath }
      })
    } else {
      // 其他网络错误
      ElMessage.error(error.message || '网络错误，请稍后重试')
    }

    return Promise.reject(error)
  }
)

export default instance

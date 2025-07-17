import axios from 'axios'

// 创建axios实例
const api = axios.create({
  baseURL: '/api', // 使用代理
  timeout: 10000
})

// 请求拦截器
api.interceptors.request.use(
  config => {
    // 从localStorage获取token
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = token
    }
    return config
  },
  error => {
    return Promise.reject(error)
  }
)

// 响应拦截器
api.interceptors.response.use(
  response => {
    // 直接返回响应数据，让业务层处理成功/失败
    return response.data
  },
  error => {
    console.error('API Error:', error)
    // 如果是网络错误，返回一个标准格式
    return Promise.reject({
      success: false,
      message: 'Network error, please try again'
    })
  }
)

export default api;

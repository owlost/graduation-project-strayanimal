import api from '@/api/request'

// 用户相关API
export const userApi = {
  // 发送验证码
  sendCode: (phone) => api.post('/user/sendCode', null, {
    params: { phone }
  }),

  // 登录
  login: (loginData) => api.post('/user/login', loginData),

  // 获取当前用户信息
  getCurrentUser: () => api.get('/user/me'),

  // 位置：更新与获取
  updateLocation: (longitude, latitude) => api.put('/user/location', { longitude, latitude }),
  getLocation: () => api.get('/user/location')
}

import api from '@/api/request'

export const activityTypeApi = {
  list: () => api.get('/activity_type')
}

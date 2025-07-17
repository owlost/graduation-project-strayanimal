import api from '@/api/request'

export const groupActivityApi = {
  viewAll: () => api.get('/group_activity'),
  add: (data) => api.post('/group_activity', data),
  update: (id, data) => api.put(`/group_activity/${id}`, data),
  delete:(id) => api.delete(`/group_activity/${id}`)
}

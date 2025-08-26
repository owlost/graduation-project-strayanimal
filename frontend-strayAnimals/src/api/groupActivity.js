import api from '@/api/request'

export const groupActivityApi = {
  // list group activities with optional query params
  viewAll: (params) => api.get('/group_activity', { params }),
  add: (data) => api.post('/group_activity', data),
  update: (id, data) => api.put(`/group_activity/${id}`, data),
  delete:(id) => api.delete(`/group_activity/${id}`),

  // detail
  getById: (id) => api.get(`/group_activity/${id}`),

  // check-in related
  checkinStatus: (activityId) => api.get(`/activity_checkin/status/${activityId}`),
  checkin: (activityId, payload) => api.post(`/activity_checkin/checkin/${activityId}`, payload),

  // signup
  enroll: (activityId) => api.post(`/activity_signup/enrollActivity/${activityId}`)
}

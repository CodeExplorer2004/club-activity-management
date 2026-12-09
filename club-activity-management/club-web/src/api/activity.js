import { http } from '../utils/http'

export const activityApi = {
  list: (params) => http.get('/activities', { params }),
  leaderList: (params) => http.get('/leader/activities', { params }),
  create: (payload) => http.post('/leader/activities', payload),
  update: (id, payload) => http.put(`/leader/activities/${id}`, payload),
  submit: (id) => http.post(`/leader/activities/${id}/submit`),
  withdraw: (id) => http.post(`/leader/activities/${id}/withdraw`),
  cancelActivity: (id, reason) => http.post(`/leader/activities/${id}/cancel`, { reason }),
  pending: (params) => http.get('/admin/activities/pending', { params }),
  decide: (id, decision, reason) => http.patch(`/admin/activities/${id}/decision`, { decision, reason }),
  register: (id) => http.post(`/activities/${id}/registrations`),
  myRegistrations: (params) => http.get('/me/registrations', { params }),
  myReviews: (params) => http.get('/me/reviews', { params }),
  leaderFeedback: (id, params) => http.get(`/leader/activities/${id}/reviews`, { params }),
  adminFeedback: (id, params) => http.get(`/admin/activities/${id}/reviews`, { params }),
  cancel: (id) => http.patch(`/registrations/${id}/cancel`),
  registrations: (activityId, params) => http.get(`/leader/activities/${activityId}/registrations`, { params }),
  checkIn: (registrationId) => http.patch(`/leader/registrations/${registrationId}/check-in`),
  review: (activityId, score, content) => http.post(`/activities/${activityId}/reviews`, { score, content }),
}

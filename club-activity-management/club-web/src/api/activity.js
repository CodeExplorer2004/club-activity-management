import { http } from '../utils/http'

// 活动相关接口封装，路径与后端控制器一一对应，角色限制由后端再次校验。
export const activityApi = {
  // 公开详情仅返回当前审核通过的活动。
  detail: (id) => http.get(`/activities/${id}`),
  list: (params) => http.get('/activities', { params }),
  leaderList: (params) => http.get('/leader/activities', { params }),
  create: (payload) => http.post('/leader/activities', payload),
  update: (id, payload) => http.put(`/leader/activities/${id}`, payload),
  submit: (id) => http.post(`/leader/activities/${id}/submit`),
  withdraw: (id) => http.post(`/leader/activities/${id}/withdraw`),
  cancelActivity: (id, reason) => http.post(`/leader/activities/${id}/cancel`, { reason }),
  // 活动资料仅通过鉴权接口读取，不使用公开图片地址。
  attachments: (id, params) => http.get(`/activities/${id}/attachments`, { params }),
  uploadAttachment: (id, file, category) => {
    const form = new FormData()
    form.append('file', file)
    form.append('category', category)
    return http.post(`/activities/${id}/attachments`, form, { timeout: 60000 })
  },
  removeAttachment: (id, fileId) => http.delete(`/activities/${id}/attachments/${fileId}`),
  downloadAttachment: (id, fileId) =>
    http.get(`/activities/${id}/attachments/${fileId}/download`, { responseType: 'blob', timeout: 60000 }),
  // 管理端只读查询：当前处理状态列表、基础详情及分页审核记录。
  processed: (params) => http.get('/admin/activities/processed', { params }),
  adminDetail: (id) => http.get(`/admin/activities/${id}`),
  audits: (id, params) => http.get(`/admin/activities/${id}/audits`, { params }),
  pending: (params) => http.get('/admin/activities/pending', { params }),
  decide: (id, decision, reason) => http.patch(`/admin/activities/${id}/decision`, { decision, reason }),
  register: (id) => http.post(`/activities/${id}/registrations`),
  myRegistrations: (params) => http.get('/me/registrations', { params }),
  myActivity: (id) => http.get(`/me/activities/${id}`),
  myReviews: (params) => http.get('/me/reviews', { params }),
  leaderFeedback: (id, params) => http.get(`/leader/activities/${id}/reviews`, { params }),
  adminFeedback: (id, params) => http.get(`/admin/activities/${id}/reviews`, { params }),
  cancel: (id) => http.patch(`/registrations/${id}/cancel`),
  registrations: (activityId, params) => http.get(`/leader/activities/${activityId}/registrations`, { params }),
  checkIn: (registrationId) => http.patch(`/leader/registrations/${registrationId}/check-in`),
  review: (activityId, score, content) => http.post(`/activities/${activityId}/reviews`, { score, content }),
}

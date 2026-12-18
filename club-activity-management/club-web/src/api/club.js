import { http } from '../utils/http'

// 社团、成员与入社申请接口，按角色拆分公开浏览、学生、负责人和管理员路径。
export const clubApi = {
  uploadLogo: (id, file) => { const form = new FormData(); form.append('file', file); return http.post(`/leader/clubs/${id}/logo`, form) },
  removeLogo: (id) => http.delete(`/leader/clubs/${id}/logo`),
  setStatus: (id, status) => http.patch(`/admin/clubs/${id}/status`, { status }),
  myClubs: (params) => http.get('/me/clubs', { params }),
  leave: (clubId) => http.delete(`/me/clubs/${clubId}/membership`),
  members: (clubId, params) => http.get(`/leader/clubs/${clubId}/members`, { params }),
  removeMember: (clubId, userId) => http.delete(`/leader/clubs/${clubId}/members/${userId}`),
  leaderList: (params) => http.get('/leader/clubs', { params }),
  list: (params) => http.get('/clubs', { params }),
  adminList: (params) => http.get('/admin/clubs', { params }),
  create: (payload) => http.post('/admin/clubs', payload),
  update: (id, payload) => http.put(`/admin/clubs/${id}`, payload),
  transferLeader: (id, leaderUserId) => http.patch(`/admin/clubs/${id}/leader`, { leaderUserId }),
  apply: (clubId, reason) => http.post(`/clubs/${clubId}/join-applications`, { reason }),
  myApplications: (params) => http.get('/me/join-applications', { params }),
  withdrawApplication: (id) => http.patch(`/me/join-applications/${id}/withdraw`),
  leaderApplications: (params) => http.get('/leader/join-applications', { params }),
  decideApplication: (id, decision, reason) =>
    http.patch(`/leader/join-applications/${id}`, { decision, reason }),
}

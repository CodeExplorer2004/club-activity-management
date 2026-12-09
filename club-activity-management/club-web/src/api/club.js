import { http } from '../utils/http'

export const clubApi = {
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
  leaderApplications: (params) => http.get('/leader/join-applications', { params }),
  decideApplication: (id, decision, reason) =>
    http.patch(`/leader/join-applications/${id}`, { decision, reason }),
}

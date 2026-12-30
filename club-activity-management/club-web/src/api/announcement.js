import { http } from '../utils/http'

// 阅读与管理分开查询，公告不计入个人消息的未读数。
export const announcementApi = {
  list: (params) => http.get('/announcements', { params }),
  detail: (id) => http.get(`/announcements/${id}`),
  manage: (params) => http.get('/announcements/manage', { params }),
  publish: (payload) => http.post('/announcements', payload),
  withdraw: (id) => http.patch(`/announcements/${id}/withdraw`),
}

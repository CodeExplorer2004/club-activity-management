import { http } from '../utils/http'
export const notificationApi = {
  list: (params) => http.get('/me/notifications', { params }),
  unreadCount: () => http.get('/me/notifications/unread-count'),
  markRead: (id) => http.patch(`/me/notifications/${id}/read`),
  markAllRead: () => http.patch('/me/notifications/read-all'),
}

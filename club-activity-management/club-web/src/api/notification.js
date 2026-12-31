import { http } from '../utils/http'
// 本人消息接口，接收人由后端登录态确定；查询和已读操作不传 userId。
export const notificationApi = {
  list: (params) => http.get('/me/notifications', { params }),
  unreadCount: () => http.get('/me/notifications/unread-count'),
  markRead: (id) => http.patch(`/me/notifications/${id}/read`),
  markAllRead: () => http.patch('/me/notifications/read-all'),
}

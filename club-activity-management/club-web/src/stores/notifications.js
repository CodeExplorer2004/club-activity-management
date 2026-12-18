import { reactive } from 'vue'
import { notificationApi } from '../api/notification'
import { session } from './session'
// 顶部角标共享未读总数；null 表示本次查询失败，不能当成“没有未读消息”。
export const notificationState = reactive({ unreadCount: 0 })
let latest = 0
// 注销或切换账号时同时使旧请求失效，避免前一账号的未读数回填。
export function resetUnread() { latest++; notificationState.unreadCount = 0 }
// 请求序号处理连续刷新，Token 比较隔离跨账号响应；失败不触发额外重试或轮询。
export async function refreshUnread() {
  const token = session.state.token
  const request = ++latest
  if (!token) { notificationState.unreadCount = 0; return }
  try {
    const { data } = await notificationApi.unreadCount()
    if (request === latest && token === session.state.token) notificationState.unreadCount = data.count
  } catch {
    if (request === latest && token === session.state.token) notificationState.unreadCount = null
  }
}

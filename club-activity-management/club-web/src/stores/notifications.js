import { reactive } from 'vue'
import { notificationApi } from '../api/notification'
import { session } from './session'
export const notificationState = reactive({ unreadCount: 0 })
let latest = 0
export function resetUnread() { latest++; notificationState.unreadCount = 0 }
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

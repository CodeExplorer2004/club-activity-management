import { afterEach, expect, it } from 'vitest'
import { http } from '../utils/http'
import { session } from './session'
import { notificationState, refreshUnread, resetUnread } from './notifications'
const adapter = http.defaults.adapter
afterEach(() => { http.defaults.adapter = adapter; session.logout(); resetUnread() })
it('does not let an old account response replace the current unread count', async () => {
  let finishOld
  http.defaults.adapter = config => new Promise(resolve => { finishOld = () => resolve({ config, status: 200, headers: {}, data: { code: 0, data: { count: 99 } } }) })
  session.login('old-token', { id: 1, roles: [] })
  const pending = refreshUnread()
  await new Promise(resolve => setTimeout(resolve, 0))
  session.login('new-token', { id: 2, roles: [] })
  resetUnread()
  http.defaults.adapter = async config => ({ config, status: 200, headers: {}, data: { code: 0, data: { count: 2 } } })
  await refreshUnread()
  finishOld()
  await pending
  expect(notificationState.unreadCount).toBe(2)
  session.logout()
  await refreshUnread()
  expect(notificationState.unreadCount).toBe(0)
})

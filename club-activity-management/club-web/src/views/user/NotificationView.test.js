import { createRenderer, ssrContextKey } from 'vue'
import { afterEach, expect, it, vi } from 'vitest'
import { ElMessage } from 'element-plus'
import NotificationView from './NotificationView.vue'
import { http } from '../../utils/http'
import { session } from '../../stores/session'
import { notificationState, resetUnread } from '../../stores/notifications'
const adapter = http.defaults.adapter
let app
afterEach(() => { app?.unmount(); http.defaults.adapter = adapter; session.logout(); resetUnread(); vi.restoreAllMocks() })
it('loads messages and refreshes the unread badge after individual and all-read actions', async () => {
  notificationState.unreadCount = 3
  session.login('token', { id: 1, roles: ['STUDENT'] })
  const writes = []
  http.defaults.adapter = async config => {
    if (config.method === 'patch') writes.push(config.url)
    return { config, status: 200, headers: {}, data: { code: 0, data: config.url.endsWith('unread-count') ? { count: 0 } : { records: [{ id: 3, title: '申请结果', content: '通过', isRead: false }], total: 1 } } }
  }
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  const renderer = createRenderer({ createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null })
  app = renderer.createApp(NotificationView)
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  app.mount({})
  const page = app._instance.setupState
  await new Promise(resolve => setTimeout(resolve, 0))
  expect(page.records[0].title).toBe('申请结果')
  expect(notificationState.unreadCount).toBe(0)
  await page.markRead(page.records[0])
  await page.markAllRead()
  expect(writes).toEqual(['/me/notifications/3/read', '/me/notifications/read-all'])
  expect(notificationState.unreadCount).toBe(0)
})

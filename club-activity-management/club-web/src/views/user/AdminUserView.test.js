import { createRenderer, ssrContextKey } from 'vue'
import { afterEach, expect, it, vi } from 'vitest'
import { ElMessage, ElMessageBox } from 'element-plus'
import AdminUser from './AdminUserView.vue'
import { http } from '../../utils/http'
const adapter = http.defaults.adapter
let app
afterEach(() => { app?.unmount(); http.defaults.adapter = adapter; vi.restoreAllMocks() })
it('only changes account state after confirmation and refreshes the list', async () => {
  const writes = []
  http.defaults.adapter = async (config) => {
    if (config.method === 'patch') writes.push({ url: config.url, data: JSON.parse(config.data) })
    return { config, status: 200, headers: {}, data: { code: 0, data: { records: [], total: 0 } } }
  }
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  const confirm = vi.spyOn(ElMessageBox, 'confirm').mockRejectedValue('cancel')
  const renderer = createRenderer({ createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null })
  app = renderer.createApp(AdminUser)
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  app.mount({})
  const page = app._instance.setupState
  const row = { id: 12, realName: '学生', enabled: true }
  await page.changeEnabled(row)
  expect(writes).toEqual([])
  confirm.mockResolvedValue('confirm')
  await page.changeEnabled(row)
  expect(writes).toEqual([{ url: '/admin/users/12/enabled', data: { enabled: false } }])
  expect(page.submitting).toBe(false)
})

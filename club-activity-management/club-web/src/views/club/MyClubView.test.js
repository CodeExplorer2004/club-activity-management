import { createRenderer, ssrContextKey } from 'vue'
import { afterEach, expect, it, vi } from 'vitest'
import { ElMessage, ElMessageBox } from 'element-plus'
import MyClub from './MyClubView.vue'
import { http } from '../../utils/http'

const originalAdapter = http.defaults.adapter
let app
afterEach(() => { app?.unmount(); http.defaults.adapter = originalAdapter; vi.restoreAllMocks() })
it('loads memberships from the current-user endpoint and requests subsequent pages', async () => {
  const requests = []
  http.defaults.adapter = async (config) => {
    requests.push({ url: config.url, params: config.params })
    return { config, status: 200, headers: {}, data: { code: 0, data: {
      records: [{ clubId: 7, name: '读书社', memberRole: 'MEMBER', joinedAt: '2026-12-09T10:00:00' }], total: 12,
    } } }
  }
  const renderer = createRenderer({
    createElement: () => ({}), createText: () => ({}), createComment: () => ({}),
    insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null,
  })
  app = renderer.createApp(MyClub)
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  app.mount({})
  const page = app._instance.setupState
  await new Promise((resolve) => setTimeout(resolve, 0))
  expect(page.clubs[0].name).toBe('读书社')
  expect(page.total).toBe(12)
  page.page = 2
  await page.load()
  expect(requests).toEqual([
    { url: '/me/clubs', params: { page: 1, size: 10 } },
    { url: '/me/clubs', params: { page: 2, size: 10 } },
  ])
  vi.spyOn(ElMessageBox, 'confirm').mockResolvedValue('confirm')
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  await page.leaveClub(page.clubs[0])
  expect(page.page).toBe(1)
  expect(requests.slice(-2)).toEqual([
    { url: '/me/clubs/7/membership', params: undefined },
    { url: '/me/clubs', params: { page: 1, size: 10 } },
  ])
})

import { createRenderer, nextTick, ssrContextKey } from 'vue'
import { afterEach, expect, it, vi } from 'vitest'
import { ElMessage, ElMessageBox } from 'element-plus'
import LeaderMember from './LeaderMemberView.vue'
import { http } from '../../utils/http'

const originalAdapter = http.defaults.adapter
let app
afterEach(() => { app?.unmount(); http.defaults.adapter = originalAdapter; vi.restoreAllMocks() })
const settle = () => new Promise((resolve) => setTimeout(resolve, 0))
it('resets paging when switching clubs and ignores the previous club response', async () => {
  const requests = []
  let finishOld
  const result = (config, records) => ({ config, status: 200, headers: {}, data: { code: 0, data: { records, total: records.length } } })
  http.defaults.adapter = async (config) => {
    requests.push({ url: config.url, params: config.params })
    if (config.url === '/leader/clubs') return result(config, [{ id: 1, name: '阅读' }, { id: 2, name: '摄影' }])
    if (config.url === '/leader/clubs/1/members') return new Promise((resolve) => { finishOld = () => resolve(result(config, [{ userId: 11 }])) })
    return result(config, [{ userId: 22 }])
  }
  const renderer = createRenderer({ createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null })
  app = renderer.createApp(LeaderMember)
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  app.mount({})
  const page = app._instance.setupState
  await settle()
  expect(page.members).toEqual([])
  page.clubId = 1
  await nextTick()
  await settle()
  page.page = 3
  page.clubId = 2
  await nextTick()
  await settle()
  expect(page.page).toBe(1)
  expect(page.members).toEqual([{ userId: 22 }])
  finishOld()
  await settle()
  expect(page.members).toEqual([{ userId: 22 }])
  page.clubId = null
  await nextTick()
  await settle()
  expect(page.members).toEqual([])
  expect(page.total).toBe(0)
  expect(requests.filter((request) => request.url.endsWith('/members'))).toEqual([
    { url: '/leader/clubs/1/members', params: { page: 1, size: 10 } },
    { url: '/leader/clubs/2/members', params: { page: 1, size: 10 } },
  ])
  page.clubId = 2
  await nextTick()
  await settle()
  vi.spyOn(ElMessageBox, 'confirm').mockResolvedValue('confirm')
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  page.page = 3
  await page.removeMember({ userId: 22, realName: '成员' })
  expect(page.page).toBe(1)
  expect(requests.some((request) => request.url === '/leader/clubs/2/members/22')).toBe(true)
})

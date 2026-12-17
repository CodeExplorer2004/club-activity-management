import { createRenderer, nextTick, ssrContextKey } from 'vue'
import { afterEach, expect, it, vi } from 'vitest'
import { ElMessage } from 'element-plus'
import Attendance from './AttendanceView.vue'
import { http } from '../../utils/http'

const adapter = http.defaults.adapter
let app
afterEach(() => { app?.unmount(); http.defaults.adapter = adapter; vi.restoreAllMocks() })
const settle = () => new Promise((resolve) => setTimeout(resolve, 0))
const response = (config, data) => ({ config, status: 200, headers: {}, data: { code: 0, data } })
const activities = [{ id: 1, phase: 'IN_PROGRESS' }, { id: 2, phase: 'IN_PROGRESS' }]
function mount() {
  const renderer = createRenderer({ createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null })
  app = renderer.createApp(Attendance)
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  app.mount({})
  return app._instance.setupState
}

it('searches by student keyword, keeps it across paging and check-in, and clears it for another activity', async () => {
  const requests = []
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  http.defaults.adapter = async (config) => {
    requests.push({ url: config.url, params: { ...config.params } })
    return response(config, config.url === '/leader/activities'
      ? { records: config.params.phase ? activities.slice(0, 1) : activities, total: config.params.phase ? 1 : 2 }
      : { records: [{ id: 9, realName: '李同学', status: 'REGISTERED' }], total: 1 })
  }
  const page = mount()
  await settle()
  await settle()
  expect(page.searchRegistrations).toBeTypeOf('function')
  page.keyword = ' 李 '
  page.page = 3
  await page.searchRegistrations()
  expect(requests.at(-1)).toEqual({ url: '/leader/activities/1/registrations', params: { page: 1, size: 10, keyword: '李' } })
  page.page = 2
  await page.loadRegistrations()
  expect(requests.at(-1).params).toMatchObject({ page: 2, keyword: '李' })
  await page.checkIn(page.registrations[0])
  expect(requests.at(-2).url).toBe('/leader/registrations/9/check-in')
  expect(requests.at(-1).params.keyword).toBe('李')
  page.activityId = 2
  await nextTick()
  await settle()
  expect(page.keyword).toBe('')
  expect(requests.at(-1)).toEqual({ url: '/leader/activities/2/registrations', params: { page: 1, size: 10, keyword: '' } })
})

it('ignores an old search after switching activity and empties the roster when selection is cleared', async () => {
  let finishOld
  const requests = []
  http.defaults.adapter = async (config) => {
    requests.push(config.url)
    if (config.url === '/leader/activities') return response(config, { records: activities, total: 2 })
    if (config.params.keyword === '旧查询') return new Promise((resolve) => { finishOld = () => resolve(response(config, { records: [{ id: 11 }], total: 1 })) })
    return response(config, { records: [{ id: config.url.includes('/2/') ? 22 : 1 }], total: 1 })
  }
  const page = mount()
  await settle()
  await settle()
  expect(page.searchRegistrations).toBeTypeOf('function')
  page.keyword = '旧查询'
  const old = page.searchRegistrations()
  page.activityId = 2
  await nextTick()
  await settle()
  finishOld()
  await old
  expect(page.registrations).toEqual([{ id: 22 }])
  expect(page.loadedActivityId).toBe(2)
  const count = requests.length
  page.activityId = null
  await nextTick()
  await settle()
  expect(page.registrations).toEqual([])
  expect(page.loadedActivityId).toBeNull()
  expect(requests).toHaveLength(count)
})

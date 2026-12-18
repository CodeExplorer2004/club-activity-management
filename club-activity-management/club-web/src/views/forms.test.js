import { createRenderer, createSSRApp, h, provide, inject, computed, nextTick, ssrContextKey } from 'vue'
import { reactive } from 'vue'
import { routerKey, routeLocationKey } from 'vue-router'
import { renderToString } from 'vue/server-renderer'
import { afterEach, expect, it, vi } from 'vitest'
import { ElMessage, ElMessageBox } from 'element-plus'
import AdminClub from './club/AdminClubView.vue'
import ActivityList from './activity/ActivityListView.vue'
import LeaderActivity from './activity/LeaderActivityView.vue'
import { http } from '../utils/http'

const originalAdapter = http.defaults.adapter
const apps = []
afterEach(() => {
  apps.forEach((app) => app.unmount())
  apps.length = 0
  http.defaults.adapter = originalAdapter
  vi.restoreAllMocks()
})

function mount(component) {
  const renderer = createRenderer({
    createElement: () => ({}), createText: () => ({}), createComment: () => ({}),
    insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {},
    parentNode: () => null, nextSibling: () => null,
  })
  const app = renderer.createApp(component)
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  const route = reactive({ query: {} })
  app.provide(routeLocationKey, route)
  app.provide(routerKey, { push: target => { route.query = target.query; return Promise.resolve() } })
  app.mount({})
  apps.push(app)
  return app._instance.setupState
}

const response = (config, data) => ({ data: { code: 0, data }, status: 200, headers: {}, config })
const settle = () => new Promise((resolve) => setTimeout(resolve, 0))

it('edits club details without sending a new leader or creating another club', async () => {
  const writes = []
  http.defaults.adapter = async (config) => {
    if (config.method === 'put' || config.method === 'post') writes.push({ url: config.url, method: config.method, data: JSON.parse(config.data) })
    return response(config, { records: [], total: 0 })
  }
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  const page = mount(AdminClub)
  await settle()
  page.openEdit({ id: 8, name: '读书社', description: '旧简介', leaderUserId: 12 })
  page.form.description = '新简介'
  await page.createClub()
  expect(writes).toEqual([{ url: '/admin/clubs/8', method: 'put', data: { name: '读书社', description: '新简介' } }])
  expect(page.dialogVisible).toBe(false)
})

it('transfers leadership through a separate action after selecting another student', async () => {
  const writes = []
  http.defaults.adapter = async (config) => {
    if (config.method === 'patch') writes.push({ url: config.url, data: JSON.parse(config.data) })
    return response(config, { records: [], total: 0 })
  }
  vi.spyOn(ElMessage, 'warning').mockImplementation(() => {})
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  const page = mount(AdminClub)
  await settle()
  page.openTransfer({ id: 8, name: '阅读社', leaderUserId: 12 })
  await page.transferLeader()
  expect(writes).toEqual([])
  page.newLeaderId = 20
  await page.transferLeader()
  expect(writes).toEqual([{ url: '/admin/clubs/8/leader', data: { leaderUserId: 20 } }])
  expect(page.transferVisible).toBe(false)
})

it('club form validates before sending and blocks duplicate creation while the server is pending', async () => {
  const requests = []
  let finish
  http.defaults.adapter = async (config) => {
    requests.push({ method: config.method, url: config.url })
    if (config.method === 'post') return new Promise((resolve) => { finish = () => resolve(response(config, null)) })
    return response(config, { records: [], total: 0, page: 1, size: 10 })
  }
  vi.spyOn(ElMessage, 'warning').mockImplementation(() => {})
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  const page = mount(AdminClub)
  await page.createClub()
  await settle()
  expect(requests.filter((request) => request.method === 'post')).toEqual([])
  Object.assign(page.form, { name: '读书社', description: '共同阅读', leaderUserId: 12 })
  const first = page.createClub()
  await settle()
  await page.createClub()
  expect(requests.filter((request) => request.method === 'post')).toEqual([{ method: 'post', url: '/admin/clubs' }])
  expect(page.submitting).toBe(true)
  finish()
  await first
  expect(page.submitting).toBe(false)
  expect(page.dialogVisible).toBe(false)
})

it('withdraws an activity and refreshes its draft state', async () => {
  const writes = []
  http.defaults.adapter = async (config) => {
    if (config.method === 'post') writes.push(config.url)
    return response(config, { records: [{ id: 9, auditStatus: 'DRAFT' }], total: 1 })
  }
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  const page = mount(LeaderActivity)
  await settle()
  await page.withdraw({ id: 9 })
  expect(writes).toEqual(['/leader/activities/9/withdraw'])
  expect(page.activities[0].auditStatus).toBe('DRAFT')
})

it('cancels an activity with a required reason and refreshes its cancelled state', async () => {
  const writes = []
  http.defaults.adapter = async (config) => {
    if (config.method === 'post') writes.push({ url: config.url, data: JSON.parse(config.data) })
    return response(config, { records: [{ id: 9, auditStatus: 'CANCELLED', cancelReason: '场地维修' }], total: 1 })
  }
  vi.spyOn(ElMessageBox, 'prompt').mockResolvedValue({ value: '场地维修' })
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  const page = mount(LeaderActivity)
  await settle()
  await page.cancelActivity({ id: 9 })
  expect(writes).toEqual([{ url: '/leader/activities/9/cancel', data: { reason: '场地维修' } }])
  expect(page.activities[0].auditStatus).toBe('CANCELLED')
})

it('uses server cancellation eligibility instead of the browser interpretation of activity dates', async () => {
  http.defaults.adapter = async (config) => response(config, { records: [], total: 0 })
  const page = mount(LeaderActivity)
  await settle()
  async function render(row) {
    page.activities = [row]
    const preview = createSSRApp({ ...LeaderActivity, setup: () => page })
    preview.component('el-card', { setup: (_, { slots }) => () => h('div', slots.default?.()) })
    preview.component('el-button', { setup: (_, { slots }) => () => h('button', slots.default?.()) })
    preview.component('el-dialog', { setup: () => () => null })
    preview.component('el-table', { props: ['data'], setup(props, { slots }) {
      provide('rows', computed(() => props.data))
      return () => h('div', slots.default?.())
    } })
    preview.component('el-table-column', { props: ['prop'], setup(props, { slots }) {
      const rows = inject('rows')
      return () => h('div', rows.value.map((item) => h('span', slots.default ? slots.default({ row: item }) : String(item[props.prop] ?? ''))))
    } })
    preview.config.warnHandler = () => {}
    return renderToString(preview)
  }
  expect(await render({ id: 9, auditStatus: 'APPROVED', phase: 'WAITING_START', canCancel: true, startAt: '2000-01-01T00:00:00' })).toContain('取消活动')
  expect(await render({ id: 9, auditStatus: 'APPROVED', phase: 'IN_PROGRESS', canCancel: false, startAt: '2100-01-01T00:00:00' })).not.toContain('取消活动')
})

it('activity phase changes reset server paging and display server-filtered records', async () => {
  const requests = []
  http.defaults.adapter = async (config) => {
    requests.push({ ...config.params })
    return response(config, { records: [{ id: 5, phase: config.params.phase }], total: 1, page: config.params.page, size: config.params.size })
  }
  const page = mount(ActivityList)
  await settle()
  page.page = 3
  await page.load()
  page.phaseFilter = 'FINISHED'
  await nextTick()
  await settle()
  expect(requests).toEqual([
    { page: 1, size: 10, phase: 'ACTIVE', keyword: '' },
    { page: 3, size: 10, phase: 'ACTIVE', keyword: '' },
    { page: 1, size: 10, phase: 'FINISHED', keyword: '' },
  ])
  expect(page.activities).toEqual([{ id: 5, phase: 'FINISHED' }])
})

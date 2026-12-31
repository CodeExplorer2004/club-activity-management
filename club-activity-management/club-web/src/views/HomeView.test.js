import { createRenderer, nextTick, ssrContextKey } from 'vue'
import { afterEach, expect, it } from 'vitest'
import HomeView from './HomeView.vue'
import { http } from '../utils/http'
import { session } from '../stores/session'

const originalAdapter = http.defaults.adapter
let app
// 等待 Vue 更新及 Axios 异步拦截器落地，不以 nextTick 代替完整请求处理。
const settle = () => new Promise(resolve => setTimeout(resolve, 0))
const reply = (config, data) => ({ config, status: 200, headers: {}, data: { code: 0, data } })
// 空记录配非零 total，专门识别把当前页长度误当成全量计数的实现。
const pageData = { records: [], total: 29, page: 1, size: 4 }

// Node 下用最小渲染器挂载组件并验证状态与请求；真实 DOM、布局和跳转另由浏览器验收。
function mount(roles, adapter, token = 'home-token') {
  if (roles) session.login(token, { id: 1, realName: '测试同学', roles })
  else session.logout()
  http.defaults.adapter = adapter
  const renderer = createRenderer({ createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null })
  app = renderer.createApp(HomeView)
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  app.mount({})
  return app._instance.setupState
}

afterEach(() => { app?.unmount(); app = undefined; http.defaults.adapter = originalAdapter; session.logout() })

it.each([
  { roles: ['ADMIN'], primary: 'ADMIN', paths: ['/admin/dashboard', '/admin/activities/pending', '/me/notifications', '/me/notifications/unread-count'], values: [29, 87, 8, 12] },
  { roles: ['STUDENT', 'LEADER'], primary: 'LEADER', paths: ['/leader/clubs', '/leader/join-applications', '/leader/activities', '/me/notifications', '/me/notifications/unread-count'], values: [29, 29, 29, 6] },
  { roles: ['STUDENT'], primary: 'STUDENT', paths: ['/me/clubs', '/me/registrations', '/me/join-applications', '/activities', '/me/notifications', '/me/notifications/unread-count'], values: [29, 29, 29, 6] },
])('loads only authorized resources for $primary and uses full totals', async ({ roles, primary, paths, values }) => {
  const requests = []
  const page = mount(roles, async config => {
    requests.push({ url: config.url, params: config.params })
    return reply(config, config.url === '/admin/dashboard' ? { userCount: 87, clubCount: 8, activityCount: 12 }
      : config.url.endsWith('/unread-count') ? { count: 6 } : pageData)
  })
  await settle()
  expect(page.primaryRole).toBe(primary)
  expect(requests.map(r => r.url).sort()).toEqual([...paths, '/announcements'].sort())
  expect(requests.find(r => r.url === '/announcements').params).toEqual({ page: 1, size: 3 })
  expect(page.stats.map(item => item.value)).toEqual(values)
  for (const request of requests.filter(r => r.params)) expect(request.params.page).toBe(1)
  if (primary === 'LEADER') {
    expect(requests.find(r => r.url === '/leader/join-applications').params.status).toBe('PENDING')
    expect(requests.find(r => r.url === '/leader/activities').params.phase).toBe('ACTIVE')
    expect(page.links.map(link => link.to)).toContain('/my/registrations')
  }
  if (primary === 'STUDENT') {
    expect(requests.find(r => r.url === '/activities').params.phase).toBe('ACTIVE')
    expect(page.stats.find(item => item.label === '报名记录').description).toContain('含已取消')
  }
  expect(page.loading).toBe(false)
})

it('gives admin priority when multiple roles coexist without losing student and leader links', async () => {
  const page = mount(['STUDENT', 'LEADER', 'ADMIN'], async config => reply(config, config.url.endsWith('unread-count') ? { count: 0 } : pageData))
  await settle()
  expect(page.primaryRole).toBe('ADMIN')
  expect(page.links.map(link => link.to)).toEqual(expect.arrayContaining(['/admin/activity-audit', '/leader/activities', '/my/registrations']))
})

it('loads public activities only for visitors and has no personal counters', async () => {
  const urls = []
  const page = mount(null, async config => { urls.push(config.url); return reply(config, pageData) })
  await settle()
  expect(urls).toEqual(['/activities'])
  expect(page.stats).toEqual([])
  expect(page.links.some(link => link.to.startsWith('/admin') || link.to.startsWith('/my'))).toBe(false)
})

it('does not invent student privileges for a signed-in account without roles', async () => {
  const urls = []
  mount([], async config => { urls.push(config.url); return reply(config, config.url.endsWith('unread-count') ? { count: 0 } : pageData) })
  await settle()
  expect(urls.sort()).toEqual(['/activities', '/announcements', '/me/notifications', '/me/notifications/unread-count'].sort())
})

it('keeps personal messages available when announcements fail and retries both on refresh', async () => {
  let fail = true
  const page = mount(['STUDENT'], async config => {
    if (config.url === '/announcements' && fail) throw new Error('offline')
    return reply(config, { records: [{ title: config.url }], total: 1, count: 1 })
  })
  await settle()
  expect(page.errors.announcements).toBe(true)
  expect(page.messages[0].title).toBe('/me/notifications')
  fail = false
  await page.load()
  expect(page.announcements[0].title).toBe('/announcements')
  expect(page.messages).toHaveLength(1)
})

it('keeps successful sections usable when one resource fails and recovers on refresh', async () => {
  let fail = true
  const page = mount(['ADMIN'], async config => {
    if (fail && config.url === '/admin/activities/pending') throw new Error('offline')
    return reply(config, config.url === '/admin/dashboard' ? { userCount: 7, clubCount: 2, activityCount: 3 }
      : config.url.endsWith('unread-count') ? { count: 1 } : pageData)
  })
  await settle()
  expect(page.stats[0].value).toBeNull()
  expect(page.stats[0].failed).toBe(true)
  expect(page.stats[1].value).toBe(7)
  expect(page.workFailed).toBe(true)
  fail = false
  await page.load()
  expect(page.workFailed).toBe(false)
  expect(page.stats[0].value).toBe(29)
})

it('shows a real zero for empty successful responses and keeps messages read-only', async () => {
  const methods = []
  const page = mount(['STUDENT'], async config => {
    methods.push(config.method)
    return reply(config, config.url.endsWith('unread-count') ? { count: 0 } : { records: [], total: 0 })
  })
  await settle()
  expect(page.stats.map(item => item.value)).toEqual([0, 0, 0, 0])
  expect(page.workItems).toEqual([])
  expect(page.messages).toEqual([])
  expect(new Set(methods)).toEqual(new Set(['get']))
})

it('discards old account responses after switching to another account', async () => {
  const pending = []
  const page = mount(['ADMIN'], config => new Promise(resolve => pending.push(() => resolve(reply(config, { ...pageData, userCount: 999, clubCount: 999, activityCount: 999 })))))
  await nextTick()
  http.defaults.adapter = async config => reply(config, config.url.endsWith('unread-count') ? { count: 2 } : { records: [], total: 2 })
  session.login('new-token', { id: 2, realName: '另一同学', roles: ['STUDENT'] })
  await nextTick()
  await settle()
  pending.forEach(resolve => resolve())
  await settle()
  expect(page.primaryRole).toBe('STUDENT')
  expect(page.stats.map(item => item.value)).toEqual([2, 2, 2, 2])
})

it('ignores older refresh results and results returned after unmount', async () => {
  const pending = []
  const page = mount(['STUDENT'], config => new Promise(resolve => pending.push(() => resolve(reply(config, { records: [], total: 999, count: 999 })))))
  await nextTick()
  http.defaults.adapter = async config => reply(config, config.url.endsWith('unread-count') ? { count: 4 } : { records: [], total: 4 })
  await page.load()
  pending.splice(0).forEach(resolve => resolve())
  await settle()
  expect(page.stats.map(item => item.value)).toEqual([4, 4, 4, 4])
  http.defaults.adapter = config => new Promise(resolve => pending.push(() => resolve(reply(config, { records: [], total: 999, count: 999 }))))
  const loading = page.load()
  await settle()
  app.unmount()
  app = undefined
  pending.forEach(resolve => resolve())
  await loading
  expect(page.stats.every(item => item.value !== 999)).toBe(true)
})

it('links the approved total to all public approved activities while keeping pending actions', async () => {
  const page = mount(['ADMIN'], async config => reply(config, config.url.endsWith('unread-count') ? { count: 0 } : pageData))
  await settle()
  expect(page.stats.find(item => item.label === '已通过活动').to).toBe('/activities?phase=ALL')
  expect(page.links.map(item => item.to)).toContain('/admin/activity-audit')
})

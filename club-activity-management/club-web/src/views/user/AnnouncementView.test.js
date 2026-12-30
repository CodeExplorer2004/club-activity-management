import { createRenderer, ssrContextKey } from 'vue'
import { createMemoryHistory, createRouter } from 'vue-router'
import { afterEach, expect, it, vi } from 'vitest'
import { ElMessage, ElMessageBox } from 'element-plus'
import AnnouncementView from './AnnouncementView.vue'
import { http } from '../../utils/http'
import { session } from '../../stores/session'

const adapter = http.defaults.adapter
const settle = () => new Promise(resolve => setTimeout(resolve, 0))
const response = (config, data) => ({ config, status: 200, headers: {}, data: { code: 0, data } })
let app, router
const requests = []

async function mount(roles, handler = () => ({ records: [], total: 0 }), path = '/announcements') {
  session.login('token', { id: 1, roles })
  http.defaults.adapter = async config => {
    requests.push(config)
    return response(config, await handler(config))
  }
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  vi.spyOn(ElMessage, 'warning').mockImplementation(() => {})
  const renderer = createRenderer({ createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null })
  app = renderer.createApp(AnnouncementView)
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  router = createRouter({ history: createMemoryHistory(), routes: [{ path: '/announcements', component: {} }] })
  app.use(router)
  await router.push(path)
  app.mount({})
  await settle()
  return app._instance.setupState
}

afterEach(() => {
  app?.unmount()
  requests.length = 0
  http.defaults.adapter = adapter
  session.logout()
  vi.restoreAllMocks()
})

it('loads reader links from the server, ignoring replaced details and unavailable notices', async () => {
  let finish
  const page = await mount(['STUDENT'], config => {
    if (config.url.endsWith('/1')) return new Promise(resolve => { finish = () => resolve({ id: 1 }) })
    if (config.url.endsWith('/2')) return { id: 2, title: '招新' }
    if (config.url.endsWith('/3')) throw Object.assign(new Error('missing'), { response: { status: 404 } })
    return { records: [], total: 0 }
  }, '/announcements?id=1')
  expect(page.canManage).toBe(false)
  await router.push('/announcements?id=2'); await settle()
  finish(); await settle()
  expect(page.detail.title).toBe('招新')
  await router.push('/announcements?id=3'); await settle()
  expect(page.detail).toBeNull()
  expect(page.detailError).toContain('不可见')
  expect(requests.some(r => r.url.endsWith('/manage'))).toBe(false)
})

it('paginates managed clubs and requires a target for a leader before publishing', async () => {
  const page = await mount(['STUDENT', 'LEADER'], config => config.url === '/leader/clubs'
    ? { records: [{ id: config.params.page }], total: 2 } : { records: [], total: 0 })
  page.page = 3
  page.tab = 'manage'
  await settle()
  expect(requests.at(-1)).toMatchObject({ url: '/announcements/manage', params: { page: 1 } })
  page.openComposer(); await settle()
  await page.more()
  expect(page.clubs.map(club => club.id)).toEqual([1, 2])
  Object.assign(page.draft, { title: ' 迎新 ', content: ' 集合\n出发 ' })
  await page.publish()
  expect(requests.some(r => r.method === 'post')).toBe(false)
  page.draft.clubId = 2
  await page.publish()
  expect(JSON.parse(requests.find(r => r.method === 'post').data)).toEqual({ title: '迎新', content: '集合\n出发', clubId: 2 })
  expect(requests.at(-1).url).toBe('/announcements/manage')
})

it('supports campus and active-club publishing and only withdraws after confirmation', async () => {
  const page = await mount(['ADMIN', 'LEADER'])
  page.tab = 'manage'; await settle()
  page.openComposer()
  Object.assign(page.draft, { title: '通知', content: '今日开放' })
  await page.publish()
  expect(JSON.parse(requests.find(r => r.method === 'post').data)).toEqual({ title: '通知', content: '今日开放' })
  page.openComposer()
  page.draft.scope = 'club'; await settle()
  expect(requests.at(-1).url).toBe('/clubs')
  Object.assign(page.draft, { title: '通知', content: '校团委来信', clubId: 12 })
  await page.publish()
  expect(JSON.parse(requests.filter(r => r.method === 'post').at(-1).data).clubId).toBe(12)
  vi.spyOn(ElMessageBox, 'confirm').mockRejectedValueOnce('cancel').mockResolvedValueOnce('confirm')
  await page.withdraw({ id: 42, title: '往期公告' })
  expect(requests.some(r => r.method === 'patch')).toBe(false)
  await page.withdraw({ id: 42, title: '往期公告' })
  expect(requests.filter(r => r.method === 'patch').map(r => r.url)).toEqual(['/announcements/42/withdraw'])
})

it('drops management responses and the open editor when the account changes', async () => {
  let finish
  const page = await mount(['ADMIN'], config => config.url.endsWith('/manage')
    ? new Promise(resolve => { finish = () => resolve({ records: [{ id: 99 }], total: 1 }) })
    : { records: [], total: 0 })
  page.tab = 'manage'; await settle()
  page.openComposer()
  session.login('new', { id: 2, roles: ['STUDENT'] })
  await settle(); finish(); await settle()
  expect(page.tab).toBe('read')
  expect(page.editing).toBe(false)
  expect(page.records).toEqual([])
  expect(requests.at(-1).url).toBe('/announcements')
})

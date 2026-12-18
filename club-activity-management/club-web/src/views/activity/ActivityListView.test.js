import { createRouter, createMemoryHistory } from 'vue-router'
import { createRenderer, h, ssrContextKey } from 'vue'
import { afterEach, expect, it, vi } from 'vitest'
import MyRegistration from './ActivityListView.vue'
import { http } from '../../utils/http'

const adapter = http.defaults.adapter
let app
afterEach(() => { app?.unmount(); http.defaults.adapter = adapter; vi.restoreAllMocks() })
const settle = () => new Promise((resolve) => setTimeout(resolve, 0))
const response = (config, data) => ({ config, status: 200, headers: {}, data: { code: 0, data } })
async function mount(initial = "/activities") {
  const renderer = createRenderer({ createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null })
  app = renderer.createApp(MyRegistration)
  app.provide(ssrContextKey, { modules: new Set() })
  for (const tag of ['el-card', 'el-drawer', 'el-descriptions', 'el-descriptions-item', 'el-button']) {
    app.component(tag, { setup: (_, { slots }) => () => h('div', slots.default?.()) })
  }
  // 该用例验收详情弹窗；表格内部作用域插槽由 Element Plus 自己管理。
  app.component('el-table', { render: () => h('div') })
  app.config.warnHandler = () => {}
  const router = createRouter({ history: createMemoryHistory(), routes: [{ path: '/:pathMatch(.*)*', component: {} }] })
  app.use(router)
  await router.push(initial)
  await router.isReady()
  app.mount({})
  return app._instance.setupState
}

it('keeps the latest public detail, supports retry and invalidates close/unmount responses', async () => {
  let finishOld
  http.defaults.adapter = async config => {
    if (config.url === '/activities') return response(config, { records: [], total: 0 })
    if (config.url.endsWith('/1')) return new Promise(resolve => { finishOld = () => resolve(response(config, { id: 1, title: '旧详情' })) })
    if (config.url.endsWith('/3')) throw Object.assign(new Error('missing'), { response: { status: 404 } })
    return response(config, { id: 2, title: '新详情', description: '<script>普通文本</script>\n安排', capacity: 20 })
  }
  const page = await mount()
  await settle()
  const first = page.openDetail({ id: 1 })
  await page.openDetail({ id: 2 })
  finishOld(); await first
  expect(page.detail.title).toBe('新详情')
  await page.openDetail({ id: 3 })
  expect(page.detail).toBeNull()
  expect(page.detailError).toBe('活动已不可公开查看')
  await page.openDetail({ id: 2 })
  expect(page.detailError).toBe('')
  const closing = page.openDetail({ id: 1 })
  await settle(); page.closeDetail(); finishOld(); await closing
  expect(page.detail).toBeNull()
  expect(page.detailVisible).toBe(false)
  const leaving = page.openDetail({ id: 1 })
  await settle(); app.unmount(); finishOld(); await leaving
  expect(page.detail).toBeNull()
})

it('reads URL phases and resets pagination on same-page and history navigation', async () => {
  const requests = []
  http.defaults.adapter = async config => { requests.push(config.params); return response(config, { records: [], total: 0 }) }
  const page = await mount('/activities?phase=ALL')
  await settle()
  expect(requests.at(-1).phase).toBe('ALL')
  const router = app.config.globalProperties.$router
  page.page = 5
  await router.push('/activities?phase=FINISHED')
  await settle()
  expect(requests.at(-1)).toMatchObject({ page: 1, phase: 'FINISHED' })
  router.back(); await settle(); await settle()
  expect(page.phaseFilter).toBe('ALL')
  router.forward(); await settle(); await settle()
  expect(page.phaseFilter).toBe('FINISHED')
  await router.push('/activities?phase=invalid')
  await settle()
  expect(page.phaseFilter).toBe('ACTIVE')
  page.phaseFilter = 'REGISTRATION_OPEN'
  await settle(); await settle()
  expect(router.currentRoute.value.query.phase).toBe('REGISTRATION_OPEN')
  await router.push('/activities')
  await settle()
  expect(page.phaseFilter).toBe('ACTIVE')
})

import { createRenderer, nextTick, ssrContextKey } from 'vue'
import { afterEach, expect, it } from 'vitest'
import JoinApplication from './JoinApplicationView.vue'
import { http } from '../../utils/http'

const adapter = http.defaults.adapter
let app
afterEach(() => { app?.unmount(); http.defaults.adapter = adapter })
const settle = () => new Promise((resolve) => setTimeout(resolve, 0))
const response = (config, data) => ({ config, status: 200, headers: {}, data: { code: 0, data } })
function mount() {
  const renderer = createRenderer({ createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null })
  app = renderer.createApp(JoinApplication)
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  app.mount({})
  return app._instance.setupState
}

it('loads pending by default and resets paging when switching to processed history', async () => {
  const requests = []
  http.defaults.adapter = async (config) => {
    requests.push({ url: config.url, params: { ...config.params } })
    return response(config, { records: [], total: 0 })
  }
  const page = mount()
  await settle()
  expect(requests[0]).toEqual({ url: '/leader/join-applications', params: { page: 1, size: 10, status: 'PENDING' } })
  page.page = 4
  page.statusFilter = 'WITHDRAWN'
  await nextTick()
  await settle()
  expect(page.page).toBe(1)
  expect(requests.at(-1).params).toEqual({ page: 1, size: 10, status: 'WITHDRAWN' })
  page.statusFilter = 'ALL'
  await nextTick()
  await settle()
  expect(requests.at(-1).params.status).toBe('ALL')
})

it('does not replace the current status page with a slower previous status response', async () => {
  let finishOld
  http.defaults.adapter = async (config) => {
    if (config.params.status === 'REJECTED') return new Promise((resolve) => { finishOld = () => resolve(response(config, { records: [{ status: 'REJECTED' }], total: 10 })) })
    return response(config, { records: [{ status: config.params.status }], total: 1 })
  }
  const page = mount()
  await settle()
  expect(page.statusFilter).toBe('PENDING')
  page.statusFilter = 'REJECTED'
  await nextTick()
  await settle()
  page.statusFilter = 'APPROVED'
  await nextTick()
  await settle()
  finishOld()
  await settle()
  expect(page.applications).toEqual([{ status: 'APPROVED' }])
  expect(page.total).toBe(1)
})

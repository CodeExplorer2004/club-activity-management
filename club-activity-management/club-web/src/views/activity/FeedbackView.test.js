import { createRenderer, nextTick, ssrContextKey } from 'vue'
import { afterEach, expect, it } from 'vitest'
import Feedback from './FeedbackView.vue'
import { http } from '../../utils/http'
const adapter = http.defaults.adapter
let app
afterEach(() => { app?.unmount(); http.defaults.adapter = adapter })
const settle = () => new Promise((resolve) => setTimeout(resolve, 0))
function mount(admin = false) {
  const renderer = createRenderer({ createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null })
  app = renderer.createApp(Feedback, { admin })
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  app.mount({})
  return app._instance.setupState
}
const response = (config, data) => ({ config, status: 200, headers: {}, data: { code: 0, data } })
it('switches activity pages without letting an old average replace the new activity and labels empty feedback', async () => {
  let finishOld
  const requests = []
  http.defaults.adapter = async (config) => {
    requests.push({ url: config.url, params: config.params })
    if (config.url === '/leader/activities') return response(config, { records: [{ id: 1 }, { id: 2 }], total: 2 })
    if (config.url.includes('/1/')) return new Promise((resolve) => { finishOld = () => resolve(response(config, { records: [{ score: 5 }], total: 8, averageScore: 4.5 })) })
    return response(config, { records: [], total: 0 })
  }
  const page = mount()
  await settle()
  page.activityId = 1
  await nextTick()
  await settle()
  page.page = 3
  page.activityId = 2
  await nextTick()
  await settle()
  expect(page.page).toBe(1)
  expect(page.averageLabel).toBe('暂无评价')
  finishOld()
  await settle()
  expect(page.total).toBe(0)
  expect(page.averageLabel).toBe('暂无评价')
  expect(requests.some((request) => request.url === '/leader/activities/2/reviews' && request.params.page === 1)).toBe(true)
})
it('uses admin feedback endpoints and renders the server activity average independently of the current page', async () => {
  const urls = []
  http.defaults.adapter = async (config) => {
    urls.push(config.url)
    return response(config, config.url.endsWith('/reviews') ? { records: [{ score: 2 }], total: 5, averageScore: 3.6 } : { records: [{ id: 3 }], total: 1 })
  }
  const page = mount(true)
  await settle()
  page.activityId = 3
  await nextTick()
  await settle()
  expect(page.averageLabel).toBe('3.60 / 5')
  expect(page.total).toBe(5)
  expect(urls).toContain('/admin/activities/3/reviews')
  expect(urls).toContain('/activities')
})

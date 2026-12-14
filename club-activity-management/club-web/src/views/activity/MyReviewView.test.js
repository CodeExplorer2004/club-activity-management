import { createRenderer, ssrContextKey } from 'vue'
import { afterEach, expect, it } from 'vitest'
import MyReview from './MyReviewView.vue'
import { http } from '../../utils/http'
const adapter = http.defaults.adapter
let app
afterEach(() => { app?.unmount(); http.defaults.adapter = adapter })
it('loads the current student reviews and sends server page parameters', async () => {
  const requests = []
  http.defaults.adapter = async (config) => {
    requests.push({ url: config.url, params: config.params })
    return { config, status: 200, headers: {}, data: { code: 0, data: { records: [{ id: 3, activityTitle: '阅读活动', score: 4, content: '收获很多' }], total: 12 } } }
  }
  const renderer = createRenderer({ createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null })
  app = renderer.createApp(MyReview)
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  app.mount({})
  const page = app._instance.setupState
  await new Promise((resolve) => setTimeout(resolve, 0))
  expect(page.reviews[0].content).toBe('收获很多')
  page.page = 2
  await page.load()
  expect(requests).toEqual([
    { url: '/me/reviews', params: { page: 1, size: 10 } },
    { url: '/me/reviews', params: { page: 2, size: 10 } },
  ])
})

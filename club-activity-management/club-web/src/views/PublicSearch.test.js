import { createRouter, createMemoryHistory } from 'vue-router'
import { createRenderer, nextTick, ssrContextKey } from 'vue'
import { afterEach, expect, it } from 'vitest'
import ClubList from './club/ClubListView.vue'
import ActivityList from './activity/ActivityListView.vue'
import { http } from '../utils/http'

const adapter = http.defaults.adapter
let app
afterEach(() => { app?.unmount(); http.defaults.adapter = adapter })
const settle = () => new Promise((resolve) => setTimeout(resolve, 0))
async function mount(component) {
  const renderer = createRenderer({ createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null })
  app = renderer.createApp(component)
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  const router = createRouter({ history: createMemoryHistory(), routes: [{ path: '/:pathMatch(.*)*', component: {} }] })
  app.use(router)
  await router.push('/activities')
  await router.isReady()
  app.mount({})
  return app._instance.setupState
}

it.each([[ClubList, '/clubs'], [ActivityList, '/activities']])('searches, pages and clears the public list without dropping its other filters', async (component, url) => {
  const requests = []
  http.defaults.adapter = async (config) => {
    requests.push({ url: config.url, params: { ...config.params } })
    return { config, status: 200, headers: {}, data: { code: 0, data: { records: [], total: 0 } } }
  }
  const page = await mount(component)
  await settle()
  page.keyword = ' 阅读 '
  expect(page.search).toBeTypeOf('function')
  page.page = 5
  await page.search()
  expect(requests.at(-1)).toEqual({ url, params: { page: 1, size: 10, keyword: '阅读', ...(url === '/activities' ? { phase: 'ACTIVE' } : {}) } })
  page.page = 2
  await page.load()
  expect(requests.at(-1).params).toMatchObject({ page: 2, keyword: '阅读' })
  if (url === '/activities') {
    page.phaseFilter = 'ALL'
    await nextTick()
    await settle()
    await settle()
    expect(requests.at(-1).params).toEqual({ page: 1, size: 10, keyword: '阅读', phase: 'ALL' })
  }
  page.keyword = ''
  await page.search()
  expect(requests.at(-1).params).toMatchObject({ page: 1, keyword: '' })
})

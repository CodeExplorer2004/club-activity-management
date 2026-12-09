import { createRenderer, nextTick, ssrContextKey } from 'vue'
import { expect, it, vi } from 'vitest'
import Dashboard from './AdminDashboardView.vue'
import { dashboardApi } from '../../api/dashboard'
import * as echarts from 'echarts'

vi.mock('../../api/dashboard', () => ({ dashboardApi: { summary: vi.fn() } }))
vi.mock('echarts', () => ({ init: vi.fn(() => ({ setOption: vi.fn(), dispose: vi.fn(), resize: vi.fn() })) }))

// A Vue host renderer exercises component lifecycle without a browser or chart canvas.
function mount() {
  const renderer = createRenderer({
    createElement: () => ({}), createText: () => ({}), createComment: () => ({}),
    insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {},
    parentNode: () => null, nextSibling: () => null,
  })
  const app = renderer.createApp(Dashboard)
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  app.directive('loading', {})
  app.mount({})
  return app
}

it('does not initialize a chart when a pending dashboard request resolves after unmount', async () => {
  let resolve
  dashboardApi.summary.mockImplementation(() => new Promise((done) => { resolve = done }))
  echarts.init.mockClear()
  const app = mount()
  app.unmount()
  resolve({ data: { clubActivityCounts: [] } })
  await nextTick()
  await nextTick()
  expect(echarts.init).not.toHaveBeenCalled()
})

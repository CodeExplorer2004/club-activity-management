import { createRenderer, h, nextTick, ssrContextKey } from 'vue'
import { afterEach, expect, it, vi } from 'vitest'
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
  app.component('el-card', { setup: (_, { slots }) => () => h('div', slots.default?.()) })
  app.mount({})
  // Node下SFC采用SSR编译，没有真实DOM ref；提供图表宿主以验收配置和生命周期。
  app._instance.setupState.chartElement = {}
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

afterEach(() => { vi.unstubAllGlobals(); vi.clearAllMocks() })
it.each([0, 1, 12, 13, 50])('shows all %i clubs and exposes a slider only above twelve', async count => {
  const disconnect = vi.fn()
  vi.stubGlobal('ResizeObserver', class { observe() {} disconnect = disconnect })
  const rows = Array.from({ length: count }, (_, i) => ({ clubName: `很长的社团名称<script>${i}`, activityCount: count - i }))
  dashboardApi.summary.mockResolvedValue({ data: { clubActivityCounts: rows } })
  const app = mount()
  await new Promise(resolve => setTimeout(resolve, 0))
  if (count) {
    const chart = echarts.init.mock.results.at(-1).value
    const option = chart.setOption.mock.calls.at(-1)[0]
    expect(option.xAxis.data).toHaveLength(count)
    expect(option.series[0].data).toEqual(rows.map(row => row.activityCount))
    expect(option.tooltip.renderMode).toBe('richText')
    expect(option.xAxis.axisLabel.hideOverlap).toBe(true)
    expect(option.dataZoom).toHaveLength(count > 12 ? 1 : 0)
    if (count > 12) expect(option.dataZoom[0]).toMatchObject({ startValue: 0, endValue: 11 })
    app.unmount()
    expect(chart.dispose).toHaveBeenCalledOnce()
    expect(disconnect).toHaveBeenCalledOnce()
  } else { expect(echarts.init).not.toHaveBeenCalled(); app.unmount() }
})
it('distinguishes a load failure from zero counts and retries successfully', async () => {
  dashboardApi.summary.mockRejectedValueOnce(new Error('offline')).mockResolvedValueOnce({ data: { clubActivityCounts: [] } })
  const app = mount()
  await new Promise(resolve => setTimeout(resolve, 0))
  const page = app._instance.setupState
  expect(page.loadError).toBe('统计加载失败，请重试')
  await page.load()
  expect(page.loadError).toBe('')
  expect(page.summary.clubActivityCounts).toEqual([])
  app.unmount()
})

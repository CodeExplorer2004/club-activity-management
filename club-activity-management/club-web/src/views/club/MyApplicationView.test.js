import { createRenderer, createSSRApp, h, provide, inject, computed, ssrContextKey } from 'vue'
import { renderToString } from 'vue/server-renderer'
import { afterEach, expect, it, vi } from 'vitest'
import { ElMessage, ElMessageBox } from 'element-plus'
import MyApplication from './MyApplicationView.vue'
import { http } from '../../utils/http'

const originalAdapter = http.defaults.adapter
let app
afterEach(() => { app?.unmount(); http.defaults.adapter = originalAdapter; vi.restoreAllMocks() })
const settle = () => new Promise((resolve) => setTimeout(resolve, 0))

function mount() {
  const root = { children: [] }
  const renderer = createRenderer({
    createElement: () => ({ children: [] }), createText: (text) => ({ text }), createComment: () => ({}),
    insert: (child, parent) => parent.children.push(child), remove() {},
    setText: (node, text) => { node.text = text }, setElementText: (node, text) => { node.text = text },
    patchProp() {}, parentNode: () => null, nextSibling: () => null,
  })
  app = renderer.createApp(MyApplication)
  app.provide(ssrContextKey, { modules: new Set() })
  app.component('el-card', { setup: (_, { slots }) => () => h('div', slots.default?.()) })
  app.component('el-table', { props: ['data'], setup(props, { slots }) {
    provide('rows', computed(() => props.data))
    return () => h('div', slots.default?.())
  } })
  app.component('el-table-column', { props: ['prop'], setup(props, { slots }) {
    const rows = inject('rows')
    return () => h('div', rows.value.map((row) => h('span', slots.default ? slots.default({ row }) : String(row[props.prop] ?? ''))))
  } })
  app.config.warnHandler = () => {}
  app.mount(root)
  const page = app._instance.setupState
  return { page, text: async () => {
    const preview = createSSRApp({ ...MyApplication, setup: () => page })
    preview._context.components = app._context.components
    preview.config.warnHandler = () => {}
    return renderToString(preview)
  } }
}

it('loads own application history with paging and renders all decisions in Chinese', async () => {
  const requests = []
  http.defaults.adapter = async (config) => {
    requests.push({ url: config.url, params: config.params })
    return { config, status: 200, headers: {}, data: { code: 0, data: {
      records: ['PENDING', 'APPROVED', 'REJECTED'].map((status, id) => ({ id, clubName: '读书社', status, applyReason: '喜欢阅读', reviewReason: status === 'REJECTED' ? '请补充信息' : null, createdAt: '2026-12-09T10:00:00' })), total: 13,
    } } }
  }
  const view = mount()
  await settle()
  const text = await view.text()
  expect(text).toContain('待审核')
  expect(text).toContain('已通过')
  expect(text).toContain('已驳回')
  expect(text).toContain('请补充信息')
  expect(view.page.total).toBe(13)
  view.page.page = 2
  await view.page.load()
  expect(requests).toEqual([
    { url: '/me/join-applications', params: { page: 1, size: 10 } },
    { url: '/me/join-applications', params: { page: 2, size: 10 } },
  ])
})

it('clears failed results and allows refreshing an empty history', async () => {
  const message = vi.spyOn(ElMessage, 'error').mockImplementation(() => {})
  http.defaults.adapter = async () => { throw new Error('暂时不可用') }
  const view = mount()
  await settle()
  expect(view.page.applications).toEqual([])
  expect(view.page.loading).toBe(false)
  expect(message).toHaveBeenCalledWith('暂时不可用')
  http.defaults.adapter = async (config) => ({ config, status: 200, headers: {}, data: { code: 0, data: { records: [], total: 0 } } })
  await view.page.load()
  expect(view.page.total).toBe(0)
})

it('confirms withdrawing a pending application, refreshes history and leaves cancellation untouched', async () => {
  const requests = []
  let withdrawn = false
  const confirm = vi.spyOn(ElMessageBox, 'confirm').mockResolvedValue('confirm')
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  http.defaults.adapter = async (config) => {
    requests.push(config.url)
    if (config.method === 'patch') withdrawn = true
    return { config, status: 200, headers: {}, data: { code: 0, data: {
      records: [{ id: 7, clubName: '读书社', status: withdrawn ? 'WITHDRAWN' : 'PENDING' }], total: 1,
    } } }
  }
  const view = mount()
  await settle()
  expect(view.page.withdraw).toBeTypeOf('function')
  expect(await view.text()).toContain('撤回申请')
  await view.page.withdraw(view.page.applications[0])
  expect(requests.slice(-2)).toEqual(['/me/join-applications/7/withdraw', '/me/join-applications'])
  const html = await view.text()
  expect(html).toContain('已撤回')
  expect(html).not.toContain('撤回申请')
  confirm.mockRejectedValue('cancel')
  const count = requests.length
  await view.page.withdraw({ id: 8, clubName: '摄影社', status: 'PENDING' })
  expect(requests).toHaveLength(count)
})

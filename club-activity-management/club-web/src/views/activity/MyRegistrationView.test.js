import { createRenderer, createSSRApp, h, ssrContextKey } from 'vue'
import { renderToString } from 'vue/server-renderer'
import { afterEach, expect, it, vi } from 'vitest'
import { ElMessage } from 'element-plus'
import MyRegistration from './MyRegistrationView.vue'
import { http } from '../../utils/http'

const adapter = http.defaults.adapter
let app
afterEach(() => { app?.unmount(); http.defaults.adapter = adapter; vi.restoreAllMocks() })
const settle = () => new Promise((resolve) => setTimeout(resolve, 0))
const response = (config, data) => ({ config, status: 200, headers: {}, data: { code: 0, data } })
function mount() {
  const renderer = createRenderer({ createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null })
  app = renderer.createApp(MyRegistration)
  app.provide(ssrContextKey, { modules: new Set() })
  for (const tag of ['el-card', 'el-dialog', 'el-descriptions', 'el-descriptions-item']) {
    app.component(tag, { setup: (_, { slots }) => () => h('div', slots.default?.()) })
  }
  // 该用例验收详情弹窗；表格内部作用域插槽由 Element Plus 自己管理。
  app.component('el-table', { render: () => h('div') })
  app.config.warnHandler = () => {}
  app.mount({})
  return app._instance.setupState
}

it('opens complete activity details from own history including current registration and cancellation', async () => {
  http.defaults.adapter = async (config) => response(config, config.url === '/me/registrations'
    ? { records: [{ activityId: 7 }], total: 1 }
    : { activity: { title: '阅读分享', clubName: '读书社', location: '报告厅', description: '先分享，再讨论', startAt: '2026-12-17T14:00:00', phase: 'CANCELLED', auditStatus: 'CANCELLED', cancelReason: '场地不可用' }, registrationStatus: 'CANCELLED' })
  const page = mount()
  await settle()
  expect(page.openDetail).toBeTypeOf('function')
  await page.openDetail(page.registrations[0])
  const preview = createSSRApp({ ...MyRegistration, setup: () => page })
  preview._context.components = app._context.components
  preview.config.warnHandler = () => {}
  const html = await renderToString(preview)
  for (const text of ['阅读分享', '读书社', '报告厅', '先分享，再讨论', '2026-12-17 14:00:00', '场地不可用', '已取消']) expect(html).toContain(text)
})

it('ignores a slow old detail and clears stale content on failure', async () => {
  let finishOld
  vi.spyOn(ElMessage, 'error').mockImplementation(() => {})
  http.defaults.adapter = async (config) => {
    if (config.url === '/me/registrations') return response(config, { records: [], total: 0 })
    if (config.url.endsWith('/1')) return new Promise((resolve) => { finishOld = () => resolve(response(config, { activity: { title: '旧详情' } })) })
    if (config.url.endsWith('/3')) throw new Error('详情加载失败')
    return response(config, { activity: { title: '新详情' } })
  }
  const page = mount()
  await settle()
  expect(page.openDetail).toBeTypeOf('function')
  const first = page.openDetail({ activityId: 1 })
  await page.openDetail({ activityId: 2 })
  finishOld()
  await first
  expect(page.detail.activity.title).toBe('新详情')
  await page.openDetail({ activityId: 3 })
  expect(page.detail).toBeNull()
  expect(page.detailLoading).toBe(false)
  expect(ElMessage.error).toHaveBeenCalledWith('详情加载失败')
})

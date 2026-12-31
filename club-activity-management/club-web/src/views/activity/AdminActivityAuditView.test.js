import { createRenderer, h, ssrContextKey } from 'vue'
import { afterEach, expect, it, vi } from 'vitest'
import MyRegistration from './AdminActivityAuditView.vue'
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

it('keeps default pending, filters processed on server and resets pages', async () => {
  const requests = []
  http.defaults.adapter = async config => { requests.push(config); return response(config, { records: [], total: 0 }) }
  const page = mount(); await settle()
  expect(requests.at(-1).url).toBe('/admin/activities/pending')
  page.page = 4; page.tab = 'processed'; await settle()
  expect(requests.at(-1).params).toMatchObject({ page: 1, status: 'ALL' })
  page.page = 3; page.status = 'CANCELLED'; page.keyword = ' 阅读 '; await settle()
  expect(requests.at(-1).params).toMatchObject({ page: 1, status: 'CANCELLED', keyword: '阅读' })
})
it('pins latest audit while browsing older pages and preserves successful regions on partial failure', async () => {
  let failDetail = true, failAudits = false
  http.defaults.adapter = async config => {
    if (config.url.endsWith('/pending')) return response(config, { records: [], total: 0 })
    if (config.url.endsWith('/audits')) {
      if (failAudits) throw new Error('offline')
      return response(config, { records: [{ id: config.params.page === 1 ? 20 : 10, decision: config.params.page === 1 ? 'APPROVE' : 'REJECT' }], total: 15 })
    }
    if (failDetail) throw new Error('offline')
    return response(config, { id: 1, auditStatus: 'PENDING' })
  }
  const page = mount(); await settle()
  await page.openRecord({ id: 1, auditStatus: 'APPROVED' })
  expect(page.detailError).toBeTruthy()
  expect(page.latestAudit.id).toBe(20)
  failDetail = false; await page.loadDetail()
  expect(page.stateChanged).toBe(true)
  page.auditPage = 2; await page.loadAudits()
  expect(page.audits[0].id).toBe(10)
  expect(page.latestAudit.id).toBe(20)
  failAudits = true; await page.loadAudits()
  expect(page.auditError).toBeTruthy()
  expect(page.detail.id).toBe(1)
  expect(page.latestAudit.id).toBe(20)
})
it('discards stale details and audits when switching, closing and leaving', async () => {
  const pending = []
  http.defaults.adapter = async config => {
    if (config.url.endsWith('/pending')) return response(config, { records: [], total: 0 })
    if (config.url.includes('/1')) return new Promise(resolve => pending.push(() => resolve(response(config, config.url.endsWith('/audits') ? { records: [{ id: 99 }], total: 1 } : { id: 1 }))))
    return response(config, config.url.endsWith('/audits') ? { records: [], total: 0 } : { id: 2 })
  }
  const page = mount(); await settle()
  let old = page.openRecord({ id: 1 }); await settle()
  await page.openRecord({ id: 2 })
  pending.splice(0).forEach(done => done()); await old
  expect(page.detail.id).toBe(2)
  expect(page.latestAudit).toBeNull()
  old = page.openRecord({ id: 1 }); await settle(); page.closeRecord()
  pending.splice(0).forEach(done => done()); await old
  expect(page.detail).toBeNull()
  expect(page.latestLoaded).toBe(false)
  old = page.openRecord({ id: 1 }); await settle(); app.unmount()
  pending.splice(0).forEach(done => done()); await old
  expect(page.detail).toBeNull()
})

import { createRenderer, h, ssrContextKey } from 'vue'
import { afterEach, expect, it, vi } from 'vitest'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '../utils/http'
import ActivityAttachments from './ActivityAttachments.vue'

const adapter = http.defaults.adapter
const base = '/activities/12/attachments'
const plan = { id: 2, category: 'PLAN', originalName: '活动策划书.pdf', sizeBytes: 128 }
const requests = []
const settle = () => new Promise(resolve => setTimeout(resolve, 0))
let app
afterEach(() => {
  app?.unmount()
  requests.length = 0
  http.defaults.adapter = adapter
  vi.unstubAllGlobals()
  vi.restoreAllMocks()
})

async function mount(auditStatus, phase, leader = true) {
  http.defaults.adapter = async config => {
    requests.push(config)
    return { config, status: 200, headers: {}, data: { code: 0, data: { records: [plan], total: 1 } } }
  }
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  vi.spyOn(ElMessage, 'warning').mockImplementation(() => {})
  const renderer = createRenderer({
    createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {},
    setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null,
  })
  app = renderer.createApp(ActivityAttachments, { activity: { id: 12, auditStatus, phase }, leader })
  app.provide(ssrContextKey, { modules: new Set() })
  app.component('el-button', { render: () => h('button') })
  app.config.warnHandler = () => {}
  app.mount({})
  await settle()
  return app._instance.setupState
}

it.each([
  ['DRAFT', 'DRAFT', true, ['PLAN']],
  ['REJECTED', 'REJECTED', true, ['PLAN']],
  ['PENDING', 'PENDING', true, []],
  ['APPROVED', 'IN_PROGRESS', true, []],
  ['APPROVED', 'FINISHED', true, ['SUMMARY', 'PHOTO']],
  ['CANCELLED', 'CANCELLED', true, []],
  ['APPROVED', 'FINISHED', false, []],
  ['REJECTED', 'REJECTED', false, []],
])('restricts %s / %s, leader %s, to the categories allowed at this stage', async (status, phase, leader, expected) => {
  const page = await mount(status, phase, leader)
  expect(page.editable).toEqual(expected)
  expect(requests).toHaveLength(1)
  expect(requests[0]).toMatchObject({ url: base, method: 'get', params: { page: 1, size: 10 } })
})

it('validates the selected file, submits multipart data and reloads from the first page', async () => {
  const page = await mount('APPROVED', 'FINISHED')
  const file = new File(['image'], '活动照片.png', { type: 'image/png' })
  await page.upload(file, 'SUMMARY')
  await page.upload({ type: 'image/png', size: 10485761, name: '超大.png' }, 'PHOTO')
  await page.upload(new File([], '空.pdf', { type: 'application/pdf' }), 'SUMMARY')
  expect(requests).toHaveLength(1)
  page.page = 3
  await page.upload(file, 'PHOTO')
  expect(requests[1]).toMatchObject({ url: base, method: 'post' })
  expect(requests[1].data.get('category')).toBe('PHOTO')
  expect(requests[1].data.get('file').name).toBe('活动照片.png')
  expect(requests[2].params.page).toBe(1)
})

it('asks before removal and backs up one page after deleting its last item', async () => {
  const page = await mount('DRAFT', 'DRAFT')
  const confirm = vi.spyOn(ElMessageBox, 'confirm').mockRejectedValueOnce('cancel').mockResolvedValueOnce('confirm')
  page.page = 2
  await page.remove(plan)
  expect(requests).toHaveLength(1)
  await page.remove(plan)
  expect(confirm).toHaveBeenCalledTimes(2)
  expect(requests[1]).toMatchObject({ url: base + '/2', method: 'delete' })
  expect(requests[2].params.page).toBe(1)
})

it('downloads a file by activity and attachment IDs and releases its blob URL', async () => {
  const page = await mount('PENDING', 'PENDING', false)
  const blob = new Blob(['%PDF-1.7'], { type: 'application/octet-stream' })
  const link = { click: vi.fn() }
  vi.stubGlobal('document', { createElement: () => link })
  const release = vi.spyOn(URL, 'revokeObjectURL')
  http.defaults.adapter = async config => {
    expect(config).toMatchObject({ url: base + '/2/download', responseType: 'blob' })
    return { config, data: blob, status: 200, headers: {} }
  }
  await page.download(plan)
  expect(link.download).toBe(plan.originalName)
  expect(link.click).toHaveBeenCalledOnce()
  await settle()
  expect(release).toHaveBeenCalledWith(link.href)
})

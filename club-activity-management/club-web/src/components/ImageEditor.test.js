import { createRenderer, ssrContextKey } from 'vue'
import { afterEach, expect, it, vi } from 'vitest'
import { ElMessage, ElMessageBox } from 'element-plus'
import ImageEditor from './ImageEditor.vue'
let app
afterEach(() => { app?.unmount(); vi.restoreAllMocks() })
it('rejects unsupported files and emits changes only after successful upload or confirmed removal', async () => {
  const upload = vi.fn().mockResolvedValue({ data: { logoUrl: '/uploads/images/test.png' } })
  const remove = vi.fn().mockResolvedValue({})
  const changed = vi.fn()
  vi.spyOn(ElMessage, 'warning').mockImplementation(() => {})
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  const renderer = createRenderer({ createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null })
  app = renderer.createApp(ImageEditor, { upload, remove, onChanged: changed, hasImage: true })
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  app.mount({})
  const page = app._instance.setupState
  await page.uploadImage({ raw: { type: 'text/html', size: 10 } })
  await page.uploadImage({ raw: { type: 'image/png', size: 2097153 } })
  expect(upload).not.toHaveBeenCalled()
  const file = { type: 'image/png', size: 100 }
  await page.uploadImage({ raw: file })
  expect(upload).toHaveBeenCalledWith(file)
  expect(changed).toHaveBeenCalledWith({ logoUrl: '/uploads/images/test.png' })
  const confirm = vi.spyOn(ElMessageBox, 'confirm').mockRejectedValue('cancel')
  await page.removeImage()
  expect(remove).not.toHaveBeenCalled()
  confirm.mockResolvedValue('confirm')
  await page.removeImage()
  expect(remove).toHaveBeenCalledOnce()
  expect(changed).toHaveBeenLastCalledWith(null)
})

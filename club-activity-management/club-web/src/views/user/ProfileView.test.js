import { createRenderer, ssrContextKey } from 'vue'
import { afterEach, expect, it, vi } from 'vitest'
import { ElMessage } from 'element-plus'
import Profile from './ProfileView.vue'
import { http } from '../../utils/http'
import { session } from '../../stores/session'
const adapter = http.defaults.adapter
const { replace } = vi.hoisted(() => ({ replace: vi.fn() }))
vi.mock('vue-router', () => ({ useRouter: () => ({ replace }) }))
let app
afterEach(() => { app?.unmount(); http.defaults.adapter = adapter; session.logout(); vi.restoreAllMocks(); replace.mockClear() })
it('validates the name and refreshes the persisted user after a successful update', async () => {
  const user = { id: 10, studentNo: '2026120910', realName: '原姓名', roles: ['STUDENT'] }
  session.login('original-token', user)
  const writes = []
  http.defaults.adapter = async (config) => {
    const data = config.method === 'put' ? { ...user, ...JSON.parse(config.data) } : user
    if (config.method === 'put') writes.push(config.url)
    return { config, status: 200, headers: {}, data: { code: 0, data } }
  }
  vi.spyOn(ElMessage, 'warning').mockImplementation(() => {})
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  const renderer = createRenderer({ createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null })
  app = renderer.createApp(Profile)
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  app.mount({})
  const page = app._instance.setupState
  await new Promise((resolve) => setTimeout(resolve, 0))
  expect(page.form.realName).toBe('原姓名')
  page.form.realName = ' '
  await page.save()
  expect(writes).toEqual([])
  page.form.realName = '新姓名'
  await page.save()
  expect(writes).toEqual(['/me/profile'])
  expect(session.state.user.realName).toBe('新姓名')
  expect(session.state.token).toBe('original-token')
  page.avatarChanged({ avatarUrl: '/uploads/images/avatar.png' })
  expect(session.state.user.avatarUrl).toBe('/uploads/images/avatar.png')
  expect(session.state.user.realName).toBe('新姓名')
  page.avatarChanged(null)
  expect(session.state.user.avatarUrl).toBe(null)
})

it('checks password confirmation and signs out locally after changing the password', async () => {
  session.login('token', { id: 10, realName: '姓名', roles: ['STUDENT'] })
  const writes = []
  http.defaults.adapter = async (config) => {
    if (config.method === 'put') writes.push({ url: config.url, data: JSON.parse(config.data) })
    return { config, status: 200, headers: {}, data: { code: 0, data: { id: 10, realName: '姓名', roles: ['STUDENT'] } } }
  }
  vi.spyOn(ElMessage, 'warning').mockImplementation(() => {})
  vi.spyOn(ElMessage, 'success').mockImplementation(() => {})
  const renderer = createRenderer({ createElement: () => ({}), createText: () => ({}), createComment: () => ({}), insert() {}, remove() {}, setText() {}, setElementText() {}, patchProp() {}, parentNode: () => null, nextSibling: () => null })
  app = renderer.createApp(Profile)
  app.provide(ssrContextKey, { modules: new Set() })
  app.config.warnHandler = () => {}
  app.mount({})
  const page = app._instance.setupState
  await new Promise((resolve) => setTimeout(resolve, 0))
  Object.assign(page.password, { oldPassword: 'Password123', newPassword: 'Changed123', confirmation: 'different' })
  await page.changePassword()
  expect(writes).toEqual([])
  page.password.confirmation = 'Changed123'
  await page.changePassword()
  expect(writes).toEqual([{ url: '/me/password', data: { oldPassword: 'Password123', newPassword: 'Changed123' } }])
  expect(session.state.token).toBe('')
  expect(page.password.oldPassword).toBe('')
  expect(replace).toHaveBeenCalledWith('/login')
})

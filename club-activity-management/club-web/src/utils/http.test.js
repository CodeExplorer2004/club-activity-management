import { describe, expect, it, vi } from 'vitest'
import { createSessionStore } from '../stores/session'
import { createHttpClient } from './http'

const storage = () => {
  const values = new Map()
  return {
    getItem: (key) => values.get(key) ?? null,
    setItem: (key, value) => values.set(key, value),
    removeItem: (key) => values.delete(key),
  }
}

describe('http client', () => {
  it('rejects a business failure even when HTTP status is successful', async () => {
    const client = createHttpClient(createSessionStore(storage()), vi.fn())
    client.defaults.adapter = async (config) => ({ data: { code: 400, message: '名额已满' }, status: 200, headers: {}, config })
    await expect(client.post('/test')).rejects.toMatchObject({ message: '名额已满' })
  })
  it('returns the authenticated download as a blob without applying the JSON envelope', async () => {
    const session = createSessionStore(storage())
    session.login('token-file', { id: 1, roles: ['LEADER'] })
    const client = createHttpClient(session, vi.fn())
    const pdf = new Blob(['%PDF-1.4'], { type: 'application/pdf' })
    client.defaults.adapter = async config => {
      expect(config.headers.satoken).toBe('token-file')
      return { data: pdf, status: 200, headers: {}, config }
    }
    await expect(client.get('/download', { responseType: 'blob' })).resolves.toBe(pdf)
  })
  it('decodes download errors without saving JSON and still expires the current session', async () => {
    const session = createSessionStore(storage())
    session.login('expired-token', { id: 1, roles: ['ADMIN'] })
    const navigate = vi.fn()
    const client = createHttpClient(session, navigate)
    const data = new Blob([JSON.stringify({ code: 401, message: '请重新登录' })], { type: 'application/json;charset=UTF-8' })
    client.defaults.adapter = async config => Promise.reject({ config, response: { status: 401, data, config } })
    await expect(client.get('/download', { responseType: 'blob' })).rejects.toMatchObject({
      response: { data: { message: '请重新登录' } },
    })
    expect(navigate).toHaveBeenCalledWith('/login')
    client.defaults.adapter = async config => ({ config, data, headers: {}, status: 200 })
    await expect(client.get('/download', { responseType: 'blob' })).rejects.toMatchObject({ message: '请重新登录' })
  })
  it('adds satoken header to authenticated requests', async () => {
    const session = createSessionStore(storage())
    session.login('token-abc', { id: 1, roles: ['STUDENT'] })
    const client = createHttpClient(session, vi.fn())
    client.defaults.adapter = async (config) => ({
      data: { code: 0, data: config.headers.satoken },
      status: 200,
      statusText: 'OK',
      headers: {},
      config,
    })

    const result = await client.get('/test')

    expect(result.data).toBe('token-abc')
  })

  it('clears session and navigates to login after 401', async () => {
    const session = createSessionStore(storage())
    session.login('expired-token', { id: 1, roles: ['STUDENT'] })
    const navigate = vi.fn()
    const client = createHttpClient(session, navigate)
    client.defaults.adapter = async (config) => Promise.reject({
      response: { status: 401, data: { code: 401, message: '登录状态已失效' } },
      config,
    })

    await expect(client.get('/protected')).rejects.toBeTruthy()

    expect(session.state.token).toBe('')
    expect(navigate).toHaveBeenCalledWith('/login')
  })
})

it('does not expire the new account when an old request returns unauthorized', async () => {
  const session = createSessionStore()
  session.login('old-token', { id: 1, roles: [] })
  const navigate = vi.fn()
  const client = createHttpClient(session, navigate)
  let rejectOld
  client.defaults.adapter = config => new Promise((resolve, reject) => { rejectOld = () => reject({ response: { status: 401, data: { code: 401 }, config }, config }) })
  const pending = client.get('/me/notifications/unread-count').catch(error => error)
  await new Promise(resolve => setTimeout(resolve, 0))
  session.login('new-token', { id: 2, roles: [] })
  rejectOld()
  await pending
  expect(session.state.token).toBe('new-token')
  expect(navigate).not.toHaveBeenCalled()
})

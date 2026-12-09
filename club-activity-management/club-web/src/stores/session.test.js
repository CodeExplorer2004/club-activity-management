import { describe, expect, it } from 'vitest'
import { createSessionStore } from './session'

function memoryStorage() {
  const values = new Map()
  return {
    getItem: (key) => values.get(key) ?? null,
    setItem: (key, value) => values.set(key, value),
    removeItem: (key) => values.delete(key),
  }
}

describe('session store', () => {
  it('persists login and restores token and roles', () => {
    const storage = memoryStorage()
    const first = createSessionStore(storage)

    first.login('token-123', { id: 7, realName: '测试学生', roles: ['STUDENT'] })
    const restored = createSessionStore(storage)

    expect(restored.state.token).toBe('token-123')
    expect(restored.state.user.realName).toBe('测试学生')
    expect(restored.hasRole('STUDENT')).toBe(true)
    expect(restored.hasRole('ADMIN')).toBe(false)
  })

  it('logout removes all persisted session data', () => {
    const storage = memoryStorage()
    const store = createSessionStore(storage)
    store.login('token-123', { id: 7, roles: ['STUDENT'] })

    store.logout()
    const restored = createSessionStore(storage)

    expect(restored.state.token).toBe('')
    expect(restored.state.user).toBeNull()
  })
})

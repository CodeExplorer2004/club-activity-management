import { expect, it } from 'vitest'
import { validateForm } from './formValidation'

it.each([
  ['login', { studentNo: 'admin', password: '' }],
  ['register', { studentNo: '1234567890', realName: '  ', password: 'abc12345' }],
  ['register', { studentNo: '1234567890', realName: '学生', password: '12345678' }],
  ['club', { name: '社团', description: '', leaderUserId: 1 }],
  ['application', { reason: '  ' }],
  ['review', { score: 0, content: '' }],
  ['activity', { clubId: 1, title: '活动', description: '说明', location: '操场', capacity: 0 }],
  ['activity', { clubId: 1, title: '活动', description: '说明', location: '操场', capacity: 1, signupStartAt: '2026-12-09T12:00:00', signupEndAt: '2026-12-08T12:00:00', startAt: '2026-12-10T12:00:00', endAt: '2026-12-11T12:00:00' }],
  ['activity', { clubId: 1, title: '活动', description: '说明', location: '操场', capacity: 1, signupStartAt: '2026-12-08T12:00:00', signupEndAt: '2026-12-10T12:00:00', startAt: '2026-12-10T12:00:00', endAt: '2026-12-11T12:00:00' }],
])('rejects invalid %s input', (type, form) => expect(validateForm(type, form)).toBeTruthy())

it('accepts an administrator login and a valid activity schedule', () => {
  expect(validateForm('login', { studentNo: 'admin', password: 'password' })).toBe('')
  expect(validateForm('activity', { clubId: 1, title: '活动', description: '说明', location: '操场', capacity: 1, signupStartAt: '2026-12-08T12:00:00', signupEndAt: '2026-12-09T12:00:00', startAt: '2026-12-10T12:00:00', endAt: '2026-12-11T12:00:00' })).toBe('')
})

import { expect, it } from 'vitest'
import { formatDateTime } from './dateTime'

it('formats ISO date time for display', () => {
  expect(formatDateTime('2026-12-08T08:00:00')).toBe('2026-12-08 08:00:00')
  expect(formatDateTime('2026-12-08T08:00')).toBe('2026-12-08 08:00:00')
  expect(formatDateTime('2026-12-08T08:00:00.123456')).toBe('2026-12-08 08:00:00')
  expect(formatDateTime('2026-12-08 08:00:00')).toBe('2026-12-08 08:00:00')
  expect(formatDateTime(null)).toBe('')
  expect(formatDateTime('')).toBe('')
})

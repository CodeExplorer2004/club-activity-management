import { expect, it } from 'vitest'
import { usePagedOptions } from './usePagedOptions'

it('loads later options and resets pages when searching without stale overwrites', async () => {
  const calls = []
  const pending = []
  const selector = usePagedOptions((params) => { calls.push(params); return new Promise((resolve) => pending.push(resolve)) }, () => {})
  const first = selector.search('学生')
  expect(calls).toEqual([{ keyword: '学生', page: 1, size: 10 }])
  pending[0]({ data: { records: [{ id: 1 }], total: 2 } })
  await first
  expect(selector.hasMore.value).toBe(true)
  const more = selector.more()
  expect(calls[1]).toEqual({ keyword: '学生', page: 2, size: 10 })
  const newer = selector.search('另一位')
  pending[2]({ data: { records: [{ id: 3 }], total: 1 } })
  await newer
  pending[1]({ data: { records: [{ id: 2 }], total: 2 } })
  await more
  expect(selector.options.value).toEqual([{ id: 3 }])
  expect(selector.hasMore.value).toBe(false)
  const reset = selector.search('')
  pending[3]({ data: { records: [{ id: 1 }], total: 2 } })
  await reset
  const last = selector.more()
  pending[4]({ data: { records: [{ id: 2 }], total: 2 } })
  await last
  expect(selector.options.value).toEqual([{ id: 1 }, { id: 2 }])
  expect(selector.hasMore.value).toBe(false)
})

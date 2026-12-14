import { describe, expect, it } from 'vitest'
import { usePagedList } from './usePagedList'
import { useSubmission } from './useSubmission'

describe('paged lists', () => {
  it('sends paging parameters and applies only the newest response', async () => {
    const pending = []
    const list = usePagedList((params) => new Promise((resolve) => pending.push({ params, resolve })), () => {})
    const first = list.load()
    list.page.value = 2
    const second = list.load()
    expect(pending.map((request) => request.params)).toEqual([{ page: 1, size: 10 }, { page: 2, size: 10 }])
    pending[1].resolve({ data: { records: [{ id: 11 }], total: 11, page: 2, size: 10 } })
    await second
    pending[0].resolve({ data: { records: [{ id: 1 }], total: 11, page: 1, size: 10 } })
    await first
    expect(list.records.value).toEqual([{ id: 11 }])
    expect(list.responseData.value.page).toBe(2)
    expect(list.total.value).toBe(11)
    expect(list.loading.value).toBe(false)
  })
  it('reports a failed list once and permits a successful reload', async () => {
    let fail = true
    const messages = []
    const list = usePagedList(async () => { if (fail) throw new Error('network'); return { data: { records: [1], total: 1 } } }, (error) => messages.push(error.message))
    await list.load()
    expect(messages).toEqual(['network'])
    expect(list.responseData.value).toBeNull()
    expect(list.loading.value).toBe(false)
    fail = false
    await list.load()
    expect(list.records.value).toEqual([1])
  })
})

describe('submissions', () => {
  it('blocks duplicate work until settlement and releases the guard after a failure', async () => {
    const messages = []
    const task = useSubmission((error) => messages.push(error.message))
    let reject
    let calls = 0
    const action = () => { calls++; return new Promise((_, fail) => { reject = fail }) }
    const first = task.run(action)
    const second = task.run(action)
    expect(calls).toBe(1)
    expect(task.submitting.value).toBe(true)
    reject(new Error('failed'))
    await first
    await second
    expect(messages).toEqual(['failed'])
    expect(task.submitting.value).toBe(false)
    await task.run(async () => { calls++ })
    expect(calls).toBe(2)
  })
})

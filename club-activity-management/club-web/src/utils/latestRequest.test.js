import { describe, expect, it } from 'vitest'
import { createLatestRequestRunner } from './latestRequest'

function deferred() {
  let resolve
  const promise = new Promise((done) => { resolve = done })
  return { promise, resolve }
}

describe('createLatestRequestRunner', () => {
  it('marks only the newest overlapping request as current', async () => {
    const runLatest = createLatestRequestRunner()
    const older = deferred()
    const newer = deferred()

    const olderResult = runLatest(() => older.promise)
    const newerResult = runLatest(() => newer.promise)
    newer.resolve('new-result')
    older.resolve('old-result')

    await expect(newerResult).resolves.toEqual({ current: true, value: 'new-result' })
    await expect(olderResult).resolves.toEqual({ current: false, value: 'old-result' })
  })

  it('marks an obsolete error so pages do not show stale failure messages', async () => {
    const runLatest = createLatestRequestRunner()
    const older = deferred()
    const newer = deferred()

    const olderResult = runLatest(() => older.promise)
    const newerResult = runLatest(() => newer.promise)
    newer.resolve('new-result')
    older.resolve(Promise.reject(new Error('old-error')))

    await expect(newerResult).resolves.toEqual({ current: true, value: 'new-result' })
    const result = await olderResult
    expect(result.current).toBe(false)
    expect(result.error).toBeInstanceOf(Error)
  })
})

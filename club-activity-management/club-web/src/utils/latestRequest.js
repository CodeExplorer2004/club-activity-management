/**
 * 并发搜索时只允许最后发出的请求更新页面，防止慢速旧响应覆盖新关键词结果。
 */
export function createLatestRequestRunner() {
  let latestRequestId = 0

  return async function runLatest(request) {
    const requestId = ++latestRequestId
    try {
      const value = await request()
      return { current: requestId === latestRequestId, value }
    } catch (error) {
      return { current: requestId === latestRequestId, error }
    }
  }
}

import { ref } from 'vue'
import { ElMessage } from 'element-plus'

/**
 * 下拉选项的分页搜索与追加加载：重置时回到第一页，并用请求号防止旧响应覆盖新结果。
 */
export function usePagedOptions(fetchPage, onError = (error) => ElMessage.error(error.response?.data?.message || error.message || '选项加载失败')) {
  const options = ref([])
  const loading = ref(false)
  const hasMore = ref(false)
  let keyword = ''
  let page = 0
  let latest = 0
  async function load(reset) {
    const request = ++latest
    const requestedPage = reset ? 1 : page + 1
    loading.value = true
    if (reset) { options.value = []; hasMore.value = false }
    try {
      const { data } = await fetchPage({ keyword, page: requestedPage, size: 10 })
      if (request !== latest) return
      options.value = reset ? data.records : [...options.value, ...data.records]
      page = requestedPage
      hasMore.value = options.value.length < data.total
    } catch (error) {
      if (request === latest) onError(error)
    } finally {
      if (request === latest) loading.value = false
    }
  }
  function search(value = '') { keyword = value; return load(true) }
  function more() { if (!loading.value && hasMore.value) return load(false) }
  return { options, loading, hasMore, search, more }
}

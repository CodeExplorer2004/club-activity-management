import { ref } from 'vue'
import { ElMessage } from 'element-plus'

export function usePagedList(fetchPage, onError = (error) => ElMessage.error(error.response?.data?.message || error.message || '加载失败')) {
  const records = ref([])
  const responseData = ref(null)
  const total = ref(0)
  const page = ref(1)
  const size = ref(10)
  const loading = ref(false)
  let latest = 0
  async function load() {
    const request = ++latest
    loading.value = true
    try {
      const response = await fetchPage({ page: page.value, size: size.value })
      if (request !== latest) return
      responseData.value = response.data
      records.value = response.data.records
      total.value = response.data.total
    } catch (error) {
      if (request !== latest) return
      responseData.value = null
      records.value = []
      total.value = 0
      onError(error)
    } finally {
      if (request === latest) loading.value = false
    }
  }
  function search() { page.value = 1; return load() }
  return { records, responseData, total, page, size, loading, load, search }
}

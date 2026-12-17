import { ref } from 'vue'
import { ElMessage } from 'element-plus'

/** 提交类操作通用逻辑：执行期间禁止重复提交，错误统一交给 onError 展示。 */
export function useSubmission(onError = (error) => ElMessage.error(error.response?.data?.message || error.message || '操作失败')) {
  const submitting = ref(false)
  async function run(action) {
    if (submitting.value) return
    submitting.value = true
    try { return await action() }
    catch (error) { onError(error) }
    finally { submitting.value = false }
  }
  return { submitting, run }
}

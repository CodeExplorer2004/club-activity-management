<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { activityApi } from '../api/activity'
import { usePagedList } from '../composables/usePagedList'
import { useSubmission } from '../composables/useSubmission'
import { ActivityAuditStatus, ActivityPhase } from '../constants/business'
import { formatDateTime } from '../utils/dateTime'
import ListPagination from './ListPagination.vue'

// 父页面按活动 ID 挂载。切换活动或关闭详情后，旧请求不再触发下载、提示或刷新。
const props = defineProps({ activity: { type: Object, required: true }, leader: Boolean })
const labels = { PLAN: '策划书', SUMMARY: '活动总结', PHOTO: '现场照片' }
const editable = computed(() => {
  if (!props.leader) return []
  const { auditStatus, phase } = props.activity
  if ([ActivityAuditStatus.DRAFT, ActivityAuditStatus.REJECTED].includes(auditStatus)) return ['PLAN']
  if (auditStatus === ActivityAuditStatus.APPROVED && phase === ActivityPhase.FINISHED) return ['SUMMARY', 'PHOTO']
  return []
})
const listError = ref('')
const { records, loading, page, size, total, load, search } = usePagedList(params => {
  listError.value = ''
  return activityApi.attachments(props.activity.id, params)
}, error => { listError.value = error.response?.data?.message || '资料加载失败，请重试' })
let closed = false
const { submitting, run } = useSubmission(error => {
  if (!closed) ElMessage.error(error.response?.data?.message || error.message || '操作失败')
})
const picker = ref(null)
let selectedCategory
function choose(category) {
  selectedCategory = category
  picker.value.accept = category === 'PHOTO' ? 'image/jpeg,image/png' : 'application/pdf'
  picker.value.value = ''
  picker.value.click()
}

async function upload(file, category) {
  if (!file) return
  const photo = category === 'PHOTO'
  const valid = photo ? ['image/jpeg', 'image/png'].includes(file.type) : file.type === 'application/pdf'
  if (!valid || !file.size || file.size > 10 * 1024 * 1024) {
    ElMessage.warning(photo ? '请选择非空且不超过 10 MB 的 JPG 或 PNG 照片' : '请选择非空且不超过 10 MB 的 PDF 文件')
    return
  }
  return run(async () => {
    await activityApi.uploadAttachment(props.activity.id, file, category)
    if (closed) return
    ElMessage.success('资料已上传')
    await search()
  })
}

function remove(row) {
  return run(async () => {
    try { await ElMessageBox.confirm(`确认移除“${row.originalName}”吗？`, '移除活动资料', { type: 'warning' }) }
    catch { return }
    if (closed) return
    await activityApi.removeAttachment(props.activity.id, row.id)
    if (closed) return
    ElMessage.success('资料已移除')
    if (records.value.length === 1 && page.value > 1) page.value--
    await load()
  })
}

function download(row) {
  return run(async () => {
    const blob = await activityApi.downloadAttachment(props.activity.id, row.id)
    if (closed) return
    const link = document.createElement('a')
    link.download = row.originalName
    link.href = URL.createObjectURL(blob)
    link.click()
    setTimeout(() => URL.revokeObjectURL(link.href), 0)
  })
}
onMounted(load)
onBeforeUnmount(() => { closed = true })
</script>

<template>
  <section class="attachments" aria-label="活动资料">
    <div class="actions">
      <h3>活动资料</h3>
      <input ref="picker" type="file" hidden @change="upload($event.target.files[0], selectedCategory)" />
      <el-button v-for="category in editable" :key="category" type="primary" plain size="small"
        :disabled="submitting || loading" @click="choose(category)">上传{{ labels[category] }}</el-button>
    </div>
    <p v-if="editable.length" class="muted">
      {{ editable.includes('PHOTO') ? '总结支持 PDF，照片支持 JPG 或 PNG' : '策划书支持 PDF，提交审核后锁定' }}，单个文件不超过 10 MB。
    </p>
    <div v-loading="loading" class="files">
      <template v-if="listError">
        <el-text type="danger">{{ listError }}</el-text>
        <el-button link type="primary" @click="load">重试</el-button>
      </template>
      <p v-else-if="!loading && !records.length" class="muted">暂无活动资料</p>
      <div v-for="row in records" :key="row.id" class="file">
        <el-tag size="small">{{ labels[row.category] }}</el-tag>
        <div class="name">
          {{ row.originalName }}
          <div class="muted metadata">
            <span>{{ Math.ceil(row.sizeBytes / 1024) }} KB</span>
            <span>{{ row.uploaderName }}</span>
            <span>{{ formatDateTime(row.uploadedAt) }}</span>
          </div>
        </div>
        <el-button type="primary" link :disabled="submitting" @click="download(row)">下载</el-button>
        <el-button v-if="editable.includes(row.category)" type="danger" link :disabled="submitting" @click="remove(row)">移除</el-button>
      </div>
    </div>
    <ListPagination v-if="total > 10" v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </section>
</template>

<style scoped>
.attachments { margin-top: 20px; text-align: left; }
.actions, .file { display: flex; align-items: center; gap: 10px; }
.actions h3 { margin: 0 auto 0 0; }
.attachments .el-button + .el-button { margin-left: 0; }
.files { min-height: 36px; margin-top: 10px; }
.file { padding: 10px 0; border-top: 1px solid var(--el-border-color-lighter); }
.name { flex: 1; overflow-wrap: anywhere; line-height: 1.6; }
.muted { font-size: 13px; color: var(--el-text-color-secondary); }
.metadata { display: flex; flex-wrap: wrap; gap: 0 14px; }
</style>

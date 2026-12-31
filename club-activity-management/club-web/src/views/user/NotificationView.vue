<script setup>
import { onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import ListPagination from '../../components/ListPagination.vue'
import { usePagedList } from '../../composables/usePagedList'
import { useSubmission } from '../../composables/useSubmission'
import { notificationApi } from '../../api/notification'
import { refreshUnread } from '../../stores/notifications'
import { formatDateTime } from '../../utils/dateTime'
// 空字符串对应“全部消息”，请求时省略 readStatus；已读筛选交给服务端分页前执行。
const readStatus = ref('')
const { records, total, page, size, loading, load: loadMessages, search } = usePagedList(params => notificationApi.list({ ...params, ...(readStatus.value ? { readStatus: readStatus.value } : {}) }))
const { submitting, run } = useSubmission()
watch(readStatus, search)
onMounted(load)
// 手动刷新同时更新列表与全局角标，避免两处显示来自不同次操作的结果。
async function load() { await Promise.all([loadMessages(), refreshUnread()]) }
// 筛选为未读时，标记后该条记录会离开列表，因此重新从第一页查询并同步角标。
async function markRead(row) {
  return run(async () => {
    await notificationApi.markRead(row.id)
    await Promise.all([search(), refreshUnread()])
  })
}
async function markAllRead() {
  return run(async () => {
    await notificationApi.markAllRead()
    ElMessage.success('消息已全部标记为已读')
    await Promise.all([search(), refreshUnread()])
  })
}
</script>
<template>
  <el-card class="page-card">
    <div class="toolbar">
      <h1 class="page-title" style="margin: 0">我的消息</h1>
      <div style="display: flex; gap: 10px">
        <el-select v-model="readStatus" :empty-values="[null, undefined]" aria-label="消息状态" style="width: 130px"><el-option label="全部消息" value="" /><el-option label="未读" value="UNREAD" /><el-option label="已读" value="READ" /></el-select>
        <el-button :loading="loading" @click="load">刷新</el-button>
        <el-button type="primary" :disabled="submitting" @click="markAllRead">全部已读</el-button>
      </div>
    </div>
    <el-table v-loading="loading" :data="records" empty-text="暂无消息">
      <el-table-column label="状态" width="90"><template #default="{ row }"><el-tag :type="row.isRead ? 'info' : 'primary'">{{ row.isRead ? '已读' : '未读' }}</el-tag></template></el-table-column>
      <el-table-column prop="title" label="标题" width="180" />
      <el-table-column label="内容" min-width="280"><template #default="{ row }"><span style="white-space: pre-wrap; overflow-wrap: anywhere">{{ row.content }}</span></template></el-table-column>
      <el-table-column label="时间" width="190"><template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template></el-table-column>
      <el-table-column label="操作" width="110"><template #default="{ row }"><el-button v-if="!row.isRead" link type="primary" :disabled="submitting" @click="markRead(row)">标记已读</el-button></template></el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
</template>

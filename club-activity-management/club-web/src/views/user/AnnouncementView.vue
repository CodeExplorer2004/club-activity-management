<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { announcementApi } from '../../api/announcement'
import { clubApi } from '../../api/club'
import ListPagination from '../../components/ListPagination.vue'
import { usePagedList } from '../../composables/usePagedList'
import { usePagedOptions } from '../../composables/usePagedOptions'
import { useSubmission } from '../../composables/useSubmission'
import { Role, roleNames } from '../../constants/business'
import { session } from '../../stores/session'
import { formatDateTime } from '../../utils/dateTime'

const router = useRouter()
const route = useRoute()
const admin = computed(() => session.hasRole(Role.ADMIN))
const canManage = computed(() => admin.value || session.hasRole(Role.LEADER))
const account = computed(() => [session.state.token, admin.value, canManage.value])
const tab = ref('read')
const managing = computed(() => canManage.value && tab.value === 'manage')
const listError = ref('')
const { records, page, size, total, loading, load, search } = usePagedList(params => {
  listError.value = ''
  if (!session.state.token) return { data: { records: [], total: 0 } }
  return managing.value ? announcementApi.manage(params) : announcementApi.list(params)
}, () => { listError.value = '公告加载失败，请刷新重试' })

// 从首页和阅读列表打开的链接都重新校验可见性，不能直接展示缓存的公告正文。
const detailId = computed(() => typeof route.query.id === 'string' && /^\d+$/.test(route.query.id) ? route.query.id : null)
const detail = ref(null)
const detailError = ref('')
const retry = ref(0)
watch([detailId, account, retry], async ([id], _, onCleanup) => {
  detail.value = null
  detailError.value = ''
  if (!id || !session.state.token) return
  let current = true
  onCleanup(() => { current = false })
  try {
    const response = await announcementApi.detail(id)
    if (current) detail.value = response.data
  } catch (error) {
    if (current) detailError.value = [403, 404].includes(error.response?.status)
      ? '公告已撤下或对你不可见' : '公告详情加载失败'
  }
}, { immediate: true })

function closeDetail() {
  detail.value = null
  if (detailId.value) router.replace('/announcements')
}

const { submitting, run } = useSubmission()
const editing = ref(false)
const draft = ref({})
const { options: clubs, loading: clubsLoading, hasMore, search: searchClubs, more } = usePagedOptions(
  params => admin.value ? clubApi.list(params) : clubApi.leaderList(params),
)
function openComposer() {
  draft.value = { scope: admin.value ? 'all' : 'club', title: '', content: '', clubId: null }
  editing.value = true
}
watch([editing, () => draft.value.scope], ([open, scope]) => {
  if (open && scope === 'club') searchClubs()
})

function publish() {
  const title = draft.value.title.trim()
  const content = draft.value.content.trim()
  if (!title || !content) return ElMessage.warning('请填写公告标题和正文')
  const payload = { title, content }
  if (!admin.value || draft.value.scope === 'club') {
    if (!draft.value.clubId) return ElMessage.warning('请选择接收公告的社团')
    payload.clubId = draft.value.clubId
  }
  const author = account.value
  return run(async () => {
    await announcementApi.publish(payload)
    if (author !== account.value) return
    editing.value = false
    ElMessage.success('公告已发布')
    await search()
  })
}

function withdraw(row) {
  const author = account.value
  return run(async () => {
    try {
      await ElMessageBox.confirm(`确定撤下“${row.title}”吗？撤下后读者将无法查看。`, '撤下公告', { type: 'warning' })
    } catch { return }
    if (author !== account.value) return
    await announcementApi.withdraw(row.id)
    if (author !== account.value) return
    ElMessage.success('公告已撤下')
    await load()
  })
}

watch(account, () => {
  tab.value = 'read'
  editing.value = false
  draft.value = {}
})
watch([account, tab], () => {
  records.value = []
  total.value = 0
  search()
}, { immediate: true })
</script>

<template>
  <el-card class="page-card">
    <div class="toolbar">
      <h1 class="page-title">通知公告</h1>
      <el-button :loading="loading" @click="load">刷新</el-button>
      <el-button v-if="managing" type="primary" :disabled="submitting" @click="openComposer">发布公告</el-button>
    </div>
    <el-tabs v-if="canManage" v-model="tab">
      <el-tab-pane name="read" label="公告列表" />
      <el-tab-pane name="manage" label="公告管理" />
    </el-tabs>
    <el-alert v-if="listError" :title="listError" type="error" :closable="false" />
    <el-table v-loading="loading" :data="records" empty-text="暂无公告">
      <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
      <el-table-column label="接收范围" min-width="130" show-overflow-tooltip>
        <template #default="{ row }">{{ row.clubName || '全校' }}</template>
      </el-table-column>
      <el-table-column prop="publisherName" label="发布人" min-width="100" show-overflow-tooltip />
      <el-table-column label="发布时间" width="180">
        <template #default="{ row }">{{ formatDateTime(row.publishedAt) }}</template>
      </el-table-column>
      <el-table-column v-if="managing" label="状态" width="92">
        <template #default="{ row }">
          <el-tag :type="row.withdrawnAt ? 'info' : 'success'">{{ row.withdrawnAt ? '已撤下' : '已发布' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" :width="managing ? 146 : 100" fixed="right">
        <template #default="{ row }">
          <template v-if="managing">
            <el-button type="primary" link @click="detail = row">查看详情</el-button>
            <el-button v-if="!row.withdrawnAt" type="danger" link :disabled="submitting" @click="withdraw(row)">撤下</el-button>
          </template>
          <el-button v-else type="primary" link @click="router.push({ query: { id: row.id } })">查看详情</el-button>
        </template>
      </el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>

  <el-dialog :model-value="Boolean(detailId || detail)" title="公告详情" width="640px" @close="closeDetail">
    <div v-if="detailError">
      <el-alert :title="detailError" type="error" :closable="false" />
      <el-button @click="retry++">重试</el-button>
    </div>
    <article v-else-if="detail">
      <h2>{{ detail.title }}</h2>
      <p class="metadata">{{ detail.clubName || '全校' }} · {{ roleNames[detail.publisherRole] }} {{ detail.publisherName }} · {{ formatDateTime(detail.publishedAt) }}</p>
      <p v-if="detail.withdrawnAt" class="metadata">已于 {{ formatDateTime(detail.withdrawnAt) }} 撤下</p>
      <div class="content">{{ detail.content }}</div>
    </article>
    <el-skeleton v-else :rows="3" animated />
  </el-dialog>

  <el-dialog v-if="canManage" v-model="editing" title="发布公告" width="600px" :close-on-click-modal="false"
    :show-close="!submitting" :close-on-press-escape="!submitting">
    <el-form label-position="top" :disabled="submitting">
      <el-form-item v-if="admin" label="接收范围">
        <el-radio-group v-model="draft.scope">
          <el-radio value="all">全校</el-radio>
          <el-radio value="club">指定社团</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item v-if="draft.scope === 'club'" label="接收社团" required>
        <el-select v-model="draft.clubId" filterable remote :remote-method="searchClubs" :loading="clubsLoading" placeholder="搜索并选择社团">
          <el-option v-for="club in clubs" :key="club.id" :label="club.name" :value="club.id" />
          <template #footer><el-button v-if="hasMore" :loading="clubsLoading" @click="more">加载更多</el-button></template>
        </el-select>
      </el-form-item>
      <el-form-item label="公告标题" required><el-input v-model="draft.title" maxlength="120" show-word-limit /></el-form-item>
      <el-form-item label="公告正文" required><el-input v-model="draft.content" type="textarea" :rows="8" maxlength="2000" show-word-limit /></el-form-item>
    </el-form>
    <template #footer>
      <el-button :disabled="submitting" @click="editing = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="publish">{{ draft.scope === 'all' ? '发布全校公告' : '发布社团公告' }}</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.page-title { margin: 0 auto 0 0; }
article { overflow-wrap: anywhere; }
article h2 { color: #233149; font-size: 20px; margin: 0; }
.metadata { color: #68768d; font-size: 13px; }
.content { white-space: pre-wrap; line-height: 1.9; border-top: 1px solid #e4e9f1; padding-top: 16px; }
</style>

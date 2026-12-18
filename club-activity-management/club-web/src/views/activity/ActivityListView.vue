<script setup>
import { ActivityPhase, Role } from '../../constants/business'

import { useSubmission } from '../../composables/useSubmission'
import ListPagination from '../../components/ListPagination.vue'
import { usePagedList } from '../../composables/usePagedList'
import { useRouter, useRoute } from 'vue-router'
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { activityApi } from '../../api/activity'
import { session } from '../../stores/session'
import { formatDateTime } from '../../utils/dateTime'
import {
  activityPhaseLabel,
  registrationActionForPhase,
} from '../../utils/activityPresentation'

const router = useRouter()
const route = useRoute()
const { submitting, run } = useSubmission()

// 活动广场：关键词与阶段一起交给后端过滤，避免只搜索当前页造成漏查。
const keyword = ref('')
const { records: activities, total, page, size, loading, load, search } = usePagedList((params) => activityApi.list({ ...params, phase: phaseFilter.value, keyword: keyword.value.trim() }))
const phaseFilters = [
  { value: 'ACTIVE', label: '未结束' },
  { value: 'ALL', label: '全部' },
  { value: 'NOT_OPEN', label: '报名未开始' },
  { value: 'REGISTRATION_OPEN', label: '报名中' },
  { value: 'WAITING_START', label: '待开始' },
  { value: ActivityPhase.IN_PROGRESS, label: '进行中' },
  { value: ActivityPhase.FINISHED, label: '已结束' },
]

// URL 是阶段筛选的唯一来源；缺失、数组或非法值统一回到“未结束”。
const phaseFilter = computed({
  get: () => phaseFilters.some(option => option.value === route.query.phase) ? route.query.phase : 'ACTIVE',
  set: phase => router.push({ query: { ...route.query, phase } }),
})

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref(null)
const detailError = ref('')
const selectedId = ref(null)
let detailRequest = 0

// 换活动、关闭或卸载均使旧请求失效；公开接口仍由后端限制为已通过活动。
async function openDetail(row) {
  selectedId.value = row.id
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  detailError.value = ''
  const request = ++detailRequest
  try {
    const response = await activityApi.detail(row.id)
    if (request === detailRequest) detail.value = response.data
  } catch (error) {
    if (request === detailRequest) detailError.value = error.response?.status === 404
      ? '活动已不可公开查看' : '详情加载失败，请重试'
  } finally {
    if (request === detailRequest) detailLoading.value = false
  }
}
function closeDetail() {
  ++detailRequest
  detailVisible.value = false
  detail.value = null
  detailLoading.value = false
}
onBeforeUnmount(closeDetail)

// 报名接口最终校验阶段、容量及重复报名；公开详情不推断本人的报名状态。
async function register(activity) {
  return run(async () => {
    if (registrationActionForPhase(activity.phase).disabled) return
    if (!session.state.token) {
      await router.push({ path: '/login', query: { redirect: route.fullPath } })
      return
    }

    await activityApi.register(activity.id)
    ElMessage.success('报名成功')
    await load()
  })
}

watch(phaseFilter, search)
onMounted(load)
</script>

<template>
  <el-card class="page-card">
    <h1 class="page-title">活动广场</h1>
    <div class="toolbar">
      <el-input v-model="keyword" placeholder="搜索活动标题或主办社团" aria-label="活动标题或主办社团" clearable style="width: 360px" @keyup.enter="search" @clear="search" />
      <el-button type="primary" @click="search">搜索</el-button>
    </div>
    <div class="toolbar">
      <span>活动阶段</span>
      <el-radio-group v-model="phaseFilter" size="small">
        <el-radio-button
          v-for="option in phaseFilters"
          :key="option.value"
          :label="option.value"
          :value="option.value"
        >{{ option.label }}</el-radio-button>
      </el-radio-group>
    </div>
    <el-table v-loading="loading" :data="activities" empty-text="当前筛选条件下暂无活动">
      <el-table-column prop="title" label="活动" width="220" />
      <el-table-column prop="clubName" label="所属社团" width="180" />
      <el-table-column prop="location" label="地点" width="150" />
      <el-table-column prop="signupEndAt" label="报名截止" width="180">
        <template #default="scope">{{ formatDateTime(scope.row.signupEndAt) }}</template>
      </el-table-column>
      <el-table-column prop="startAt" label="开始时间" width="180">
        <template #default="scope">{{ formatDateTime(scope.row.startAt) }}</template>
      </el-table-column>
      <el-table-column label="阶段" width="130">
        <template #default="scope">{{ activityPhaseLabel(scope.row.phase) }}</template>
      </el-table-column>
      <el-table-column label="操作" min-width="230">
        <template #default="scope">
          <el-button type="primary" link @click="openDetail(scope.row)">查看详情</el-button>
          <el-button
            :disabled="submitting || registrationActionForPhase(scope.row.phase).disabled"
            v-if="session.hasRole(Role.STUDENT)"
            type="primary"
            link
            :loading="submitting"
            @click="register(scope.row)"
          >{{ registrationActionForPhase(scope.row.phase).label }}</el-button>
          <span v-else-if="session.state.token" class="muted">学生账号可报名</span>
          <el-button
            :disabled="submitting || registrationActionForPhase(scope.row.phase).disabled"
            v-else
            type="primary"
            link
            :loading="submitting"
            @click="register(scope.row)"
          >{{ registrationActionForPhase(scope.row.phase).disabled
            ? registrationActionForPhase(scope.row.phase).label
            : '登录后报名' }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
  <el-drawer v-model="detailVisible" title="活动详情" size="min(680px, 100%)" @close="closeDetail">
    <div v-loading="detailLoading">
      <el-alert v-if="detailError" :title="detailError" type="error" :closable="false" />
      <el-button v-if="detailError" @click="openDetail({ id: selectedId })">重试</el-button>
      <el-descriptions v-if="detail" :column="1" border>
        <el-descriptions-item label="活动名称"><span style="white-space: pre-wrap">{{ detail.title ?? '—' }}</span></el-descriptions-item>
        <el-descriptions-item label="主办社团"><span style="white-space: pre-wrap">{{ detail.clubName ?? '—' }}</span></el-descriptions-item>
        <el-descriptions-item label="地点"><span style="white-space: pre-wrap">{{ detail.location ?? '—' }}</span></el-descriptions-item>
        <el-descriptions-item label="人数上限"><span style="white-space: pre-wrap">{{ detail.capacity ?? '—' }}</span></el-descriptions-item>
        <el-descriptions-item label="活动安排"><span style="white-space: pre-wrap">{{ detail.description ?? '—' }}</span></el-descriptions-item>
        <el-descriptions-item label="报名开始"><span style="white-space: pre-wrap">{{ formatDateTime(detail.signupStartAt) }}</span></el-descriptions-item>
        <el-descriptions-item label="报名截止"><span style="white-space: pre-wrap">{{ formatDateTime(detail.signupEndAt) }}</span></el-descriptions-item>
        <el-descriptions-item label="活动开始"><span style="white-space: pre-wrap">{{ formatDateTime(detail.startAt) }}</span></el-descriptions-item>
        <el-descriptions-item label="活动结束"><span style="white-space: pre-wrap">{{ formatDateTime(detail.endAt) }}</span></el-descriptions-item>
        <el-descriptions-item label="当前阶段"><span style="white-space: pre-wrap">{{ activityPhaseLabel(detail.phase) }}</span></el-descriptions-item>
      </el-descriptions>
    </div>
    <template #footer>
      <el-button @click="closeDetail">关闭</el-button>
      <template v-if="detail">
        <el-button v-if="session.hasRole(Role.STUDENT) || !session.state.token" type="primary"
          :disabled="submitting || registrationActionForPhase(detail.phase).disabled" :loading="submitting" @click="register(detail)">
          {{ !session.state.token && !registrationActionForPhase(detail.phase).disabled ? '登录后报名' : registrationActionForPhase(detail.phase).label }}
        </el-button>
        <span v-else class="muted">学生账号可报名</span>
      </template>
    </template>
  </el-drawer>
</template>

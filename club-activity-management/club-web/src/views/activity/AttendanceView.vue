<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { ActivityPhase, RegistrationStatus } from '../../constants/business'
import { activityApi } from '../../api/activity'
import { usePagedList } from '../../composables/usePagedList'
import { usePagedOptions } from '../../composables/usePagedOptions'
import { useSubmission } from '../../composables/useSubmission'
import ListPagination from '../../components/ListPagination.vue'
import { activityPhaseLabel, registrationStatusLabel } from '../../utils/activityPresentation'

const activityId = ref(null)
const keyword = ref('')
const initialActivity = ref(null)
const activitiesLoaded = ref(false)
const hasInProgressActivity = ref(false)
// 记录当前报名名单对应的活动 ID，避免切换活动后旧名单还能触发签到。
const loadedActivityId = ref(null)
const { submitting, run } = useSubmission()
const { options: activities, loading: activityLoading, hasMore: moreActivities, search: searchActivities, more: loadMoreActivities } = usePagedOptions(activityApi.leaderList)
const { records: registrations, total, page, size, loading, load: loadRegistrations, search: searchRegistrations } = usePagedList(async (params) => {
  const requestedId = activityId.value
  if (!requestedId) return { data: { records: [], total: 0 } }
  const response = await activityApi.registrations(requestedId, { ...params, keyword: keyword.value.trim() })
  if (activityId.value === requestedId) loadedActivityId.value = requestedId
  return response
})
const selectedActivity = computed(() => activities.value.find((activity) => activity.id === activityId.value) || (initialActivity.value?.id === activityId.value ? initialActivity.value : null))
const registrationEmptyText = computed(() => !activityId.value ? '请先选择活动' : keyword.value.trim() ? '没有匹配的报名学生' : '暂无报名学生')

watch(activityId, () => {
  // 换活动时清空查人条件，旧查询的慢响应仍由 usePagedList 统一丢弃。
  keyword.value = ''
  registrations.value = []
  total.value = 0
  page.value = 1
  loadedActivityId.value = null
  loadRegistrations()
})

// 初次加载时优先选中一个进行中的活动（额外请求 size=1），没有时仅提示但不能签到。
async function loadActivities() {
  await searchActivities()
  try {
    const { data } = await activityApi.leaderList({ page: 1, size: 1, phase: ActivityPhase.IN_PROGRESS })
    hasInProgressActivity.value = data.total > 0
    const current = data.records[0]
    if (current) {
      initialActivity.value = current
      activityId.value = current.id
    }
    activitiesLoaded.value = true
  } catch (error) { ElMessage.error(error.response?.data?.message || '加载活动失败') }
}

// 签到前再次确认名单属于当前活动且活动正在进行，防止界面滞后导致误操作。
async function checkIn(row) {
  if (loadedActivityId.value !== activityId.value) { ElMessage.warning('请先重新加载当前活动的报名名单'); return }
  if (selectedActivity.value?.phase !== ActivityPhase.IN_PROGRESS) { ElMessage.warning('只能在活动进行期间签到'); return }
  return run(async () => {
    await activityApi.checkIn(row.id)
    ElMessage.success('签到成功')
    await loadRegistrations()
  })
}

onMounted(loadActivities)
</script>

<template>
  <el-card class="page-card">
    <h1 class="page-title">活动签到</h1>
    <div class="toolbar">
      <el-select :loading="activityLoading" v-model="activityId" placeholder="请选择本人负责的活动" clearable style="width: 520px">
        <el-option v-if="initialActivity && !activities.some((activity) => activity.id === initialActivity.id)" :label="`${initialActivity.title} / ${initialActivity.clubName} / ${activityPhaseLabel(initialActivity.phase)}`" :value="initialActivity.id" />
        <el-option
          v-for="activity in activities"
          :key="activity.id"
          :label="`${activity.title} / ${activity.clubName} / ${activityPhaseLabel(activity.phase)}`"
          :value="activity.id"
        />
        <template #footer><el-button v-if="moreActivities" :loading="activityLoading" @click="loadMoreActivities">加载更多</el-button></template>
      </el-select>
      <el-tag v-if="selectedActivity" :type="selectedActivity.phase === ActivityPhase.IN_PROGRESS ? 'success' : 'info'">
        {{ activityPhaseLabel(selectedActivity.phase) }}
      </el-tag>
    </div>
    <div class="toolbar">
      <el-input v-model="keyword" :disabled="!activityId" placeholder="输入学号或姓名查找报名学生" aria-label="学号或姓名" clearable style="width: 360px" @keyup.enter="searchRegistrations" @clear="searchRegistrations" />
      <el-button type="primary" :disabled="!activityId" @click="searchRegistrations">搜索</el-button>
    </div>
    <el-alert
      v-if="activitiesLoaded && !hasInProgressActivity"
      title="当前没有可签到的进行中活动"
      description="你仍可选择其他活动查看报名名单，但只能在活动进行期间确认签到。"
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 16px"
    />
    <el-table v-loading="loading" :data="registrations" :empty-text="registrationEmptyText">
      <el-table-column prop="studentNo" label="学号" />
      <el-table-column prop="realName" label="姓名" />
      <el-table-column label="状态">
        <template #default="scope">{{ registrationStatusLabel(scope.row.status) }}</template>
      </el-table-column>
      <el-table-column label="操作">
        <template #default="scope">
          <el-button
            :disabled="submitting || loading"
            v-if="scope.row.status === RegistrationStatus.REGISTERED
              && loadedActivityId === activityId
              && selectedActivity?.phase === ActivityPhase.IN_PROGRESS"
            type="success"
            link
            @click="checkIn(scope.row)"
          >确认签到</el-button>
        </template>
      </el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="loadRegistrations" />
  </el-card>
</template>

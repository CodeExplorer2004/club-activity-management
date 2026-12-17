<script setup>
import { ActivityPhase, Role } from '../../constants/business'

import { useSubmission } from '../../composables/useSubmission'
import ListPagination from '../../components/ListPagination.vue'
import { usePagedList } from '../../composables/usePagedList'
import { onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { activityApi } from '../../api/activity'
import { session } from '../../stores/session'
import { formatDateTime } from '../../utils/dateTime'
import {
  activityPhaseLabel,
  registrationActionForPhase,
} from '../../utils/activityPresentation'

const { submitting, run } = useSubmission()

// 活动广场：关键词与阶段一起交给后端过滤，避免只搜索当前页造成漏查。
const keyword = ref('')
const { records: activities, total, page, size, loading, load, search } = usePagedList((params) => activityApi.list({ ...params, phase: phaseFilter.value, keyword: keyword.value.trim() }))
const phaseFilter = ref('ACTIVE')
const phaseFilters = [
  { value: 'ACTIVE', label: '未结束' },
  { value: 'ALL', label: '全部' },
  { value: 'NOT_OPEN', label: '报名未开始' },
  { value: 'REGISTRATION_OPEN', label: '报名中' },
  { value: 'WAITING_START', label: '待开始' },
  { value: ActivityPhase.IN_PROGRESS, label: '进行中' },
  { value: ActivityPhase.FINISHED, label: '已结束' },
]

// 报名成功后重新加载列表，使名额与阶段展示保持最新。
async function register(activity) {
  return run(async () => {
    if (registrationActionForPhase(activity.phase).disabled) return
    if (!session.state.token) {
      ElMessage.warning('请先登录')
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
      <el-table-column label="操作" width="130">
        <template #default="scope">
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
</template>

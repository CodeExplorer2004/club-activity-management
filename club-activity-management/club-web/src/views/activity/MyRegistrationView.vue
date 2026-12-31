<script setup>
import { RegistrationStatus } from '../../constants/business'

import { validateForm } from '../../utils/formValidation'
import { useSubmission } from '../../composables/useSubmission'
import ListPagination from '../../components/ListPagination.vue'
import { usePagedList } from '../../composables/usePagedList'
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { activityApi } from '../../api/activity'
import { activityPhaseLabel, registrationStatusLabel } from '../../utils/activityPresentation'
import { formatDateTime } from '../../utils/dateTime'
import { createLatestRequestRunner } from '../../utils/latestRequest'

const { submitting, run } = useSubmission()

// 我的活动：展示本人报名记录，可取消报名或对已结束活动提交一次评价。
const { records: registrations, total, page, size, loading, load } = usePagedList(activityApi.myRegistrations)
const now = ref(Date.now())

function canCancelRegistration(row) {
  return row.status === RegistrationStatus.REGISTERED && now.value <= row.signupEndAtMillis
}

// 只在当前页最近的报名截止时刻之后刷新按钮，无需轮询接口。
watch(registrations, (records, _, onCleanup) => {
  let timer
  function updateCancellationButtons() {
    now.value = Date.now()
    const nextDeadline = Math.min(...records.filter(canCancelRegistration).map(row => row.signupEndAtMillis))
    if (Number.isFinite(nextDeadline)) {
      timer = setTimeout(updateCancellationButtons, Math.min(nextDeadline - now.value + 1, 2_147_483_647))
    }
  }
  updateCancellationButtons()
  onCleanup(() => clearTimeout(timer))
})
const reviewVisible = ref(false)
const selected = ref(null)
const review = reactive({ score: 5, content: '' })
const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref(null)
const runDetail = createLatestRequestRunner()

// 从本人历史专用接口读取详情，已取消活动也可查看；只接纳最后一次点击的响应。
async function openDetail(row) {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  const result = await runDetail(() => activityApi.myActivity(row.activityId))
  if (!result.current) return
  detailLoading.value = false
  if (result.error) {
    ElMessage.error(result.error.response?.data?.message || result.error.message || '详情加载失败')
    return
  }
  detail.value = result.value.data
}

async function cancel(row) {
  return run(async () => {
    await activityApi.cancel(row.id)
    ElMessage.success('已取消报名')
    await load()
  })
}

// 打开评价弹窗时重置评分与内容，避免沿用上一条记录输入。
function openReview(row) {
  selected.value = row
  review.score = 5
  review.content = ''
  reviewVisible.value = true
}

// 提交前先做前端校验，成功后关闭弹窗并刷新报名列表以更新 canReview 状态。
async function submitReview() {
  const validationError = validateForm('review', review)
  if (validationError) { ElMessage.warning(validationError); return }
  return run(async () => {
    await activityApi.review(selected.value.activityId, review.score, review.content)
    ElMessage.success('评价已提交')
    reviewVisible.value = false
    await load()
  })
}

onMounted(load)
</script>

<template>
  <el-card class="page-card">
    <h1 class="page-title">我的活动</h1>
    <el-table v-loading="loading" :data="registrations">
      <el-table-column prop="activityTitle" label="活动" />
      <el-table-column prop="registeredAt" label="报名时间" width="180">
        <template #default="scope">{{ formatDateTime(scope.row.registeredAt) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="scope">{{ registrationStatusLabel(scope.row.status) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="260">
        <template #default="scope">
          <el-button type="primary" link @click="openDetail(scope.row)">查看详情</el-button>
          <el-button :disabled="submitting" v-if="canCancelRegistration(scope.row)" type="danger" link @click="cancel(scope.row)">取消报名</el-button>
          <el-button :disabled="submitting" v-if="scope.row.canReview" type="primary" link @click="openReview(scope.row)">活动评价</el-button>
        </template>
      </el-table-column>
      <el-table-column label="活动取消说明" min-width="200"><template #default="{ row }"><span v-if="row.activityAuditStatus === 'CANCELLED'">活动已取消：{{ row.activityCancelReason }}（{{ formatDateTime(row.activityCancelledAt) }}）</span><span v-else>—</span></template></el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
  <el-dialog v-model="detailVisible" title="活动详情" width="680px">
    <div v-loading="detailLoading">
      <el-descriptions v-if="detail" :column="1" border>
        <el-descriptions-item label="活动名称">{{ detail.activity.title }}</el-descriptions-item>
        <el-descriptions-item label="主办社团">{{ detail.activity.clubName }}</el-descriptions-item>
        <el-descriptions-item label="地点">{{ detail.activity.location }}</el-descriptions-item>
        <el-descriptions-item label="活动安排"><span style="white-space: pre-wrap">{{ detail.activity.description }}</span></el-descriptions-item>
        <el-descriptions-item label="人数上限">{{ detail.activity.capacity }}</el-descriptions-item>
        <el-descriptions-item label="报名开始">{{ formatDateTime(detail.activity.signupStartAt) }}</el-descriptions-item>
        <el-descriptions-item label="报名截止">{{ formatDateTime(detail.activity.signupEndAt) }}</el-descriptions-item>
        <el-descriptions-item label="活动开始">{{ formatDateTime(detail.activity.startAt) }}</el-descriptions-item>
        <el-descriptions-item label="活动结束">{{ formatDateTime(detail.activity.endAt) }}</el-descriptions-item>
        <el-descriptions-item label="活动阶段">{{ activityPhaseLabel(detail.activity.phase) }}</el-descriptions-item>
        <el-descriptions-item label="报名状态">{{ registrationStatusLabel(detail.registrationStatus) }}</el-descriptions-item>
        <el-descriptions-item label="签到状态">{{ detail.registrationStatus === RegistrationStatus.CHECKED_IN ? '已签到' : '未签到' }}</el-descriptions-item>
        <el-descriptions-item label="本人报名时间">{{ formatDateTime(detail.registeredAt) }}</el-descriptions-item>
        <el-descriptions-item v-if="detail.cancelledAt" label="报名取消时间">{{ formatDateTime(detail.cancelledAt) }}</el-descriptions-item>
        <el-descriptions-item v-if="detail.activity.auditStatus === 'CANCELLED'" label="活动取消说明">{{ detail.activity.cancelReason }}（{{ formatDateTime(detail.activity.cancelledAt) }}）</el-descriptions-item>
      </el-descriptions>
      <p v-else-if="!detailLoading" class="muted">暂无详情，请关闭后重试</p>
    </div>
  </el-dialog>
  <el-dialog v-model="reviewVisible" title="活动评价" width="480px">
    <el-form label-position="top">
      <el-form-item label="评分"><el-rate v-model="review.score" /></el-form-item>
      <el-form-item label="评价内容"><el-input v-model="review.content" type="textarea" :rows="4" /></el-form-item>
    </el-form>
    <template #footer><el-button :disabled="submitting" type="primary" :loading="submitting" @click="submitReview">提交评价</el-button></template>
  </el-dialog>
</template>

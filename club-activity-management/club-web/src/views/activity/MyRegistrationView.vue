<script setup>
import { RegistrationStatus } from '../../constants/business'

import { validateForm } from '../../utils/formValidation'
import { useSubmission } from '../../composables/useSubmission'
import ListPagination from '../../components/ListPagination.vue'
import { usePagedList } from '../../composables/usePagedList'
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { activityApi } from '../../api/activity'
import { registrationStatusLabel } from '../../utils/activityPresentation'
import { formatDateTime } from '../../utils/dateTime'

const { submitting, run } = useSubmission()

// 我的活动：展示本人报名记录，可取消报名或对已结束活动提交一次评价。
const { records: registrations, total, page, size, loading, load } = usePagedList(activityApi.myRegistrations)
const reviewVisible = ref(false)
const selected = ref(null)
const review = reactive({ score: 5, content: '' })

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
      <el-table-column label="操作" width="180">
        <template #default="scope">
          <el-button :disabled="submitting" v-if="scope.row.status === RegistrationStatus.REGISTERED" type="danger" link @click="cancel(scope.row)">取消报名</el-button>
          <el-button :disabled="submitting" v-if="scope.row.canReview" type="primary" link @click="openReview(scope.row)">活动评价</el-button>
        </template>
      </el-table-column>
      <el-table-column label="活动取消说明" min-width="200"><template #default="{ row }"><span v-if="row.activityAuditStatus === 'CANCELLED'">活动已取消：{{ row.activityCancelReason }}（{{ formatDateTime(row.activityCancelledAt) }}）</span><span v-else>—</span></template></el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
  <el-dialog v-model="reviewVisible" title="活动评价" width="480px">
    <el-form label-position="top">
      <el-form-item label="评分"><el-rate v-model="review.score" /></el-form-item>
      <el-form-item label="评价内容"><el-input v-model="review.content" type="textarea" :rows="4" /></el-form-item>
    </el-form>
    <template #footer><el-button :disabled="submitting" type="primary" :loading="submitting" @click="submitReview">提交评价</el-button></template>
  </el-dialog>
</template>

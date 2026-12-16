<script setup>
import { Decision } from '../../constants/business'

import { useSubmission } from '../../composables/useSubmission'
import ListPagination from '../../components/ListPagination.vue'
import { usePagedList } from '../../composables/usePagedList'
import { onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { activityApi } from '../../api/activity'
import { formatDateTime } from '../../utils/dateTime'

const { submitting, run } = useSubmission()

// 管理员活动审核：通过无需理由，驳回必须填写 1 到 500 字理由，取消弹窗不提交请求。
const { records: activities, total, page, size, loading, load } = usePagedList(activityApi.pending)

async function decide(row, decision) {
  return run(async () => {
    let reason = null
    if (decision === Decision.REJECT) {
      try {
        reason = (await ElMessageBox.prompt('请输入驳回理由', '驳回活动', { inputType: 'textarea', inputValidator: (value) => Boolean(value?.trim()) && value.length <= 500 || '请填写1到500字驳回理由' })).value
      } catch { return }
    }

    await activityApi.decide(row.id, decision, reason)
    ElMessage.success('审核完成')
    await load()
  })
}

onMounted(load)
</script>

<template>
  <el-card class="page-card">
    <h1 class="page-title">活动审核</h1>
    <el-table v-loading="loading" :data="activities" empty-text="暂无待审核活动">
      <el-table-column type="expand">
        <template #default="scope">
          <el-descriptions :column="2" border style="margin: 12px 24px">
            <el-descriptions-item label="活动详情" :span="2">{{ scope.row.description }}</el-descriptions-item>
            <el-descriptions-item label="活动地点">{{ scope.row.location }}</el-descriptions-item>
            <el-descriptions-item label="人数上限">{{ scope.row.capacity }}</el-descriptions-item>
            <el-descriptions-item label="报名开始">{{ formatDateTime(scope.row.signupStartAt) }}</el-descriptions-item>
            <el-descriptions-item label="报名截止">{{ formatDateTime(scope.row.signupEndAt) }}</el-descriptions-item>
            <el-descriptions-item label="活动开始">{{ formatDateTime(scope.row.startAt) }}</el-descriptions-item>
            <el-descriptions-item label="活动结束">{{ formatDateTime(scope.row.endAt) }}</el-descriptions-item>
          </el-descriptions>
        </template>
      </el-table-column>
      <el-table-column prop="title" label="活动" width="220" />
      <el-table-column prop="clubName" label="社团" width="180" />
      <el-table-column prop="location" label="地点" />
      <el-table-column prop="startAt" label="开始时间" width="180">
        <template #default="scope">{{ formatDateTime(scope.row.startAt) }}</template>
      </el-table-column>
      <el-table-column prop="capacity" label="人数" width="80" />
      <el-table-column label="操作" width="160">
        <template #default="scope">
          <el-button :disabled="submitting" type="success" link @click="decide(scope.row, Decision.APPROVE)">通过</el-button>
          <el-button :disabled="submitting" type="danger" link @click="decide(scope.row, Decision.REJECT)">驳回</el-button>
        </template>
      </el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
</template>

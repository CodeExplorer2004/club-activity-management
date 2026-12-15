<script setup>
import { ApplicationStatus, Decision } from '../../constants/business'

import { useSubmission } from '../../composables/useSubmission'
import ListPagination from '../../components/ListPagination.vue'
import { usePagedList } from '../../composables/usePagedList'
import { onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { clubApi } from '../../api/club'

const { submitting, run } = useSubmission()

// 负责人入社审批：仅待审申请显示操作按钮，驳回必须填写 1 到 500 字理由，取消弹窗不提交请求。
const { records: applications, total, page, size, loading, load } = usePagedList(clubApi.leaderApplications)

async function decide(row, decision) {
  return run(async () => {
    let reason = null
    if (decision === Decision.REJECT) {
      try {
        reason = await ElMessageBox.prompt('请输入驳回理由', '驳回申请', { inputType: 'textarea', inputValidator: (value) => Boolean(value?.trim()) && value.length <= 500 || '请填写1到500字驳回理由' })
        reason = reason.value
      } catch { return }
    }

    await clubApi.decideApplication(row.id, decision, reason)
    ElMessage.success('审批完成')
    await load()
  })
}

onMounted(load)
</script>

<template>
  <el-card class="page-card">
    <h1 class="page-title">入社申请审核</h1>
    <el-table v-loading="loading" :data="applications">
      <el-table-column prop="clubName" label="社团" width="180" />
      <el-table-column prop="studentNo" label="学号" width="140" />
      <el-table-column prop="realName" label="姓名" width="120" />
      <el-table-column prop="applyReason" label="申请理由" />
      <el-table-column prop="status" label="状态" width="110" />
      <el-table-column label="操作" width="170">
        <template #default="scope">
          <template v-if="scope.row.status === ApplicationStatus.PENDING">
            <el-button :disabled="submitting" type="success" link @click="decide(scope.row, Decision.APPROVE)">通过</el-button>
            <el-button :disabled="submitting" type="danger" link @click="decide(scope.row, Decision.REJECT)">驳回</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
</template>

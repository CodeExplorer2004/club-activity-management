<script setup>
import { onMounted } from 'vue'
import { clubApi } from '../../api/club'
import { usePagedList } from '../../composables/usePagedList'
import ListPagination from '../../components/ListPagination.vue'
import { formatDateTime } from '../../utils/dateTime'

// 我的入社申请：分页展示本人提交的申请及审批状态与理由。
const statusNames = { PENDING: '待审核', APPROVED: '已通过', REJECTED: '已驳回' }
const { records: applications, total, page, size, loading, load } = usePagedList(clubApi.myApplications)
onMounted(load)
</script>

<template>
  <el-card class="page-card">
    <div class="toolbar">
      <h1 class="page-title">我的入社申请</h1>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </div>
    <el-table v-loading="loading" :data="applications" empty-text="暂无入社申请">
      <el-table-column prop="clubName" label="社团" width="180" />
      <el-table-column prop="applyReason" label="申请理由" />
      <el-table-column prop="createdAt" label="申请时间" width="190">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="110">
        <template #default="{ row }">{{ statusNames[row.status] }}</template>
      </el-table-column>
      <el-table-column label="审批理由">
        <template #default="{ row }">{{ row.reviewReason || '—' }}</template>
      </el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
</template>

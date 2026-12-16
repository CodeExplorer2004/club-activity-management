<script setup>
import { onMounted } from 'vue'
import { activityApi } from '../../api/activity'
import { usePagedList } from '../../composables/usePagedList'
import ListPagination from '../../components/ListPagination.vue'
import { formatDateTime } from '../../utils/dateTime'
// 我的评价：分页展示本人已提交的评价，评价提交后不可修改。
const { records: reviews, total, page, size, loading, load } = usePagedList(activityApi.myReviews)
onMounted(load)
</script>
<template>
  <el-card class="page-card">
    <div class="toolbar"><h1 class="page-title">我的评价</h1><el-button :loading="loading" @click="load">刷新</el-button></div>
    <p>评价提交后不可修改。</p>
    <el-table v-loading="loading" :data="reviews" empty-text="暂无已提交的评价">
      <el-table-column prop="activityTitle" label="活动" min-width="180" />
      <el-table-column label="评分" width="100"><template #default="{ row }">{{ row.score }} / 5</template></el-table-column>
      <el-table-column label="评价内容" min-width="220"><template #default="{ row }">{{ row.content || '未填写文字评价' }}</template></el-table-column>
      <el-table-column prop="createdAt" label="提交时间" width="190">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
</template>

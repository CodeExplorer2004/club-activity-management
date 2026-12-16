<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { activityApi } from '../../api/activity'
import { usePagedList } from '../../composables/usePagedList'
import { usePagedOptions } from '../../composables/usePagedOptions'
import ListPagination from '../../components/ListPagination.vue'
import { formatDateTime } from '../../utils/dateTime'

const props = defineProps({ admin: Boolean })
// 反馈查询：admin 为 true 时使用管理员接口和全部活动，否则使用负责人接口和本人负责社团的活动。
const activityId = ref(null)
const { options: activities, loading: optionsLoading, hasMore, search: searchActivities, more } = usePagedOptions((params) =>
  props.admin ? activityApi.list({ ...params, phase: 'ALL' }) : activityApi.leaderList({ ...params, phase: 'ALL' }))
const { records: reviews, responseData, total, page, size, loading, load } = usePagedList((params) => {
  if (!activityId.value) return Promise.resolve({ data: { records: [], total: 0 } })
  return props.admin ? activityApi.adminFeedback(activityId.value, params) : activityApi.leaderFeedback(activityId.value, params)
})
const averageLabel = computed(() => responseData.value?.averageScore == null ? '暂无评价' : `${Number(responseData.value.averageScore).toFixed(2)} / 5`)
// 切换活动时先清空旧评价与平均分，再加载新活动数据。
watch(activityId, () => { reviews.value = []; responseData.value = null; total.value = 0; page.value = 1; load() })
// 角色视图切换时清空已选活动并重新加载可选活动列表。
watch(() => props.admin, () => { activityId.value = null; searchActivities() })
onMounted(() => searchActivities())
</script>
<template>
  <el-card class="page-card">
    <h1 class="page-title">{{ admin ? '活动评价反馈' : '本社团活动反馈' }}</h1>
    <div class="toolbar">
      <el-select v-model="activityId" :loading="optionsLoading" filterable clearable placeholder="选择活动查看评分与反馈" style="width: 500px">
        <el-option v-for="activity in activities" :key="activity.id" :label="`${activity.title} / ${activity.clubName}`" :value="activity.id" />
        <template #footer><el-button v-if="hasMore" :loading="optionsLoading" @click="more">加载更多</el-button></template>
      </el-select>
      <el-button :disabled="!activityId" :loading="loading" @click="load">刷新</el-button>
    </div>
    <div v-if="activityId" class="toolbar"><strong>评价数：{{ total }}</strong><strong>平均分：{{ loading ? '加载中' : averageLabel }}</strong></div>
    <el-table v-loading="loading" :data="reviews" :empty-text="activityId ? '暂无评价' : '请先选择活动'">
      <el-table-column label="评分" width="100"><template #default="{ row }">{{ row.score }} / 5</template></el-table-column>
      <el-table-column label="评价内容" min-width="220"><template #default="{ row }">{{ row.content || '未填写文字评价' }}</template></el-table-column>
      <el-table-column prop="createdAt" label="提交时间" width="190">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
</template>

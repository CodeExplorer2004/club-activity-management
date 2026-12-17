<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { dashboardApi } from '../../api/dashboard'

const summary = ref({})
const chartElement = ref(null)
const loading = ref(false)
let chart
let observer
let disposed = false

// 管理端统计概览：加载后初始化 ECharts 柱状图，并用 ResizeObserver 跟随容器缩放。
async function load() {
  loading.value = true
  try {
    const response = await dashboardApi.summary()
    // 请求返回时组件可能已卸载，disposed 标记用于阻止对已销毁 DOM 的访问。
    if (disposed) return
    summary.value = response.data
    await nextTick()
    if (disposed || !chartElement.value) return
    chart = echarts.init(chartElement.value)
    observer = new ResizeObserver(() => chart?.resize())
    observer.observe(chartElement.value)
    const rows = summary.value.clubActivityCounts || []
    chart.setOption({
      title: { text: '各社团已审核活动数量' },
      tooltip: {},
      xAxis: { type: 'category', data: rows.map((item) => item.clubName) },
      yAxis: { type: 'value', minInterval: 1 },
      series: [{ type: 'bar', data: rows.map((item) => item.activityCount), itemStyle: { color: '#409eff' } }],
    })
  } catch (error) {
    if (!disposed) ElMessage.error(error.response?.data?.message || '统计加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(load)
onBeforeUnmount(() => {
  disposed = true
  observer?.disconnect()
  chart?.dispose()
})
</script>

<template>
  <div v-loading="loading" class="page-card">
    <h1 class="page-title">数据统计</h1>
    <el-row :gutter="16">
      <el-col v-for="item in [
        ['用户', summary.userCount], ['社团', summary.clubCount], ['活动', summary.activityCount],
        ['报名', summary.registrationCount], ['签到', summary.attendanceCount], ['评价', summary.reviewCount]
      ]" :key="item[0]" :span="4">
        <el-card><el-statistic :title="item[0]" :value="item[1] || 0" /></el-card>
      </el-col>
    </el-row>
    <el-card style="margin-top: 18px"><div ref="chartElement" style="height: 380px" /></el-card>
  </div>
</template>

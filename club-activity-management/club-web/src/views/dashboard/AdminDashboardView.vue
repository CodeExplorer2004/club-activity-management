<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { dashboardApi } from '../../api/dashboard'

const summary = ref({})
const chartElement = ref(null)
const loading = ref(false)
const loadError = ref('')
let chart
let observer
let disposed = false

// 管理端统计概览：加载后初始化 ECharts 柱状图，并用 ResizeObserver 跟随容器缩放。
async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const response = await dashboardApi.summary()
    // 请求返回时组件可能已卸载，disposed 标记用于阻止对已销毁 DOM 的访问。
    if (disposed) return
    summary.value = response.data
    await nextTick()
    if (disposed || !chartElement.value) return
    const rows = summary.value.clubActivityCounts || []
    if (!rows.length) return
    if (!chart) {
      chart = echarts.init(chartElement.value)
      observer = new ResizeObserver(() => chart?.resize())
      observer.observe(chartElement.value)
    }
    // 保留全部统计项，通过值范围初始显示前12个，滑块可到达末尾社团。
    const scrollable = rows.length > 12
    chart.setOption({
      title: { text: '各社团已审核活动数量' },
      tooltip: { trigger: 'axis', renderMode: 'richText', confine: true },
      grid: { left: 50, right: 30, top: 60, bottom: scrollable ? 100 : 60 },
      dataZoom: scrollable ? [{ type: 'slider', xAxisIndex: 0, startValue: 0, endValue: 11, bottom: 12, height: 24, labelFormatter: () => '' }] : [],
      xAxis: { type: 'category', data: rows.map((item) => item.clubName), axisLabel: { interval: 0, hideOverlap: true, width: 80, overflow: 'truncate' } },
      yAxis: { type: 'value', minInterval: 1 },
      series: [{ type: 'bar', data: rows.map((item) => item.activityCount), itemStyle: { color: '#409eff' } }],
    }, true)
  } catch (error) {
    if (!disposed) loadError.value = error.response?.data?.message || '统计加载失败，请重试'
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
    <el-alert v-if="loadError" :title="loadError" type="error" :closable="false" />
    <el-button v-if="loadError" @click="load">重试</el-button>
    <el-row v-else :gutter="16">
      <el-col v-for="item in [
        ['用户', summary.userCount], ['社团', summary.clubCount], ['活动', summary.activityCount],
        ['报名', summary.registrationCount], ['签到', summary.attendanceCount], ['评价', summary.reviewCount]
      ]" :key="item[0]" :span="4">
        <el-card><el-statistic :title="item[0]" :value="item[1] || 0" /></el-card>
      </el-col>
    </el-row>
    <el-card style="margin-top: 18px">
      <p v-if="!loading && !loadError && !summary.clubActivityCounts?.length" class="muted">暂无社团活动统计</p>
      <div v-show="!loadError && summary.clubActivityCounts?.length" ref="chartElement" style="height: 420px" />
    </el-card>
  </div>
</template>

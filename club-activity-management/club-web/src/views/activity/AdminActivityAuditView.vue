<script setup>
import { Decision } from '../../constants/business'

import { useSubmission } from '../../composables/useSubmission'
import ListPagination from '../../components/ListPagination.vue'
import ActivityAttachments from '../../components/ActivityAttachments.vue'
import { usePagedList } from '../../composables/usePagedList'
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { activityApi } from '../../api/activity'
import { formatDateTime } from '../../utils/dateTime'
import { activityPhaseLabel } from '../../utils/activityPresentation'

const { submitting, run } = useSubmission()

// 管理员活动审核：通过无需理由，驳回必须填写 1 到 500 字理由，取消弹窗不提交请求。
const tab = ref('pending')
const pendingTable = ref(null)
const status = ref('ALL')
const keyword = ref('')
const listError = ref('')
const { records: activities, total, page, size, loading, load, search } = usePagedList(params => {
  listError.value = ''
  return tab.value === 'pending' ? activityApi.pending(params)
    : activityApi.processed({ ...params, status: status.value, keyword: keyword.value.trim() })
}, error => { listError.value = error.response?.data?.message || '列表加载失败，请重试' })
// 标签切换立即移除上一列表，避免处理记录在待审表中短暂出现可写操作。
watch(tab, () => { activities.value = []; total.value = 0; search() })
watch(status, search)

const detailVisible = ref(false)
const detail = ref(null)
const detailLoading = ref(false)
const detailError = ref('')
const audits = ref([])
const auditTotal = ref(0)
const auditPage = ref(1)
const auditSize = ref(10)
const auditLoading = ref(false)
const auditError = ref('')
const latestAudit = ref(null)
const latestLoaded = ref(false)
const sections = ref([])
const selected = ref(null)
let detailRequest = 0
let auditRequest = 0
const stateChanged = computed(() => detail.value && detail.value.auditStatus !== selected.value?.auditStatus)

// 详情与审核分页各自失效和重试；局部失败不会清空另一区域已经成功的数据。
async function loadDetail() {
  const request = ++detailRequest
  detailLoading.value = true
  detailError.value = ''
  try {
    const response = await activityApi.adminDetail(selected.value.id)
    if (request === detailRequest) detail.value = response.data
  } catch (error) {
    if (request === detailRequest) detailError.value = error.response?.data?.message || '活动详情加载失败'
  } finally {
    if (request === detailRequest) detailLoading.value = false
  }
}
async function loadAudits() {
  const request = ++auditRequest
  auditLoading.value = true
  auditError.value = ''
  try {
    const response = await activityApi.audits(selected.value.id, { page: auditPage.value, size: auditSize.value })
    if (request !== auditRequest) return
    audits.value = response.data.records
    auditTotal.value = response.data.total
    // 只在初次成功加载第一页时固定顶部结果，翻阅较早分页不会替换最近审核。
    if (!latestLoaded.value && auditPage.value === 1) {
      latestAudit.value = audits.value[0] || null
      latestLoaded.value = true
    }
  } catch (error) {
    if (request === auditRequest) auditError.value = error.response?.data?.message || '审核记录加载失败'
  } finally {
    if (request === auditRequest) auditLoading.value = false
  }
}
function openRecord(row) {
  selected.value = row
  detail.value = null
  latestAudit.value = null
  latestLoaded.value = false
  audits.value = []
  auditTotal.value = 0
  auditPage.value = 1
  sections.value = []
  detailVisible.value = true
  return Promise.all([loadDetail(), loadAudits()])
}
function closeRecord() {
  ++detailRequest
  ++auditRequest
  detailVisible.value = false
  detail.value = null
  audits.value = []
  latestAudit.value = null
  latestLoaded.value = false
}
onBeforeUnmount(closeRecord)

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
    <el-tabs v-model="tab">
      <el-tab-pane label="待审核" name="pending" />
      <el-tab-pane label="处理记录" name="processed" />
    </el-tabs>
    <div v-if="tab === 'processed'" class="toolbar">
      <el-select v-model="status" aria-label="处理状态" style="width: 170px">
        <el-option label="全部处理状态" value="ALL" />
        <el-option v-for="value in ['APPROVED', 'REJECTED', 'CANCELLED']" :key="value" :label="activityPhaseLabel(value)" :value="value" />
      </el-select>
      <el-input v-model="keyword" placeholder="搜索活动标题或主办社团" clearable style="width: 320px" @keyup.enter="search" @clear="search" />
      <el-button type="primary" @click="search">搜索</el-button>
    </div>
    <el-alert v-if="listError" :title="listError" type="error" :closable="false" />
    <el-button v-if="listError" @click="load">重试</el-button>
    <el-table v-if="tab === 'pending'" ref="pendingTable" v-loading="loading" :data="activities" row-key="id" empty-text="暂无待审核活动">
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
          <ActivityAttachments :key="scope.row.id" :activity="scope.row" style="margin: 16px 24px" />
        </template>
      </el-table-column>
      <el-table-column prop="title" label="活动" width="220" />
      <el-table-column prop="clubName" label="社团" width="180" />
      <el-table-column prop="location" label="地点" />
      <el-table-column prop="startAt" label="开始时间" width="180">
        <template #default="scope">{{ formatDateTime(scope.row.startAt) }}</template>
      </el-table-column>
      <el-table-column prop="capacity" label="人数" width="80" />
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="scope">
          <el-button type="primary" link @click="pendingTable.toggleRowExpansion(scope.row)">详情与资料</el-button>
          <el-button :disabled="submitting" type="success" link @click="decide(scope.row, Decision.APPROVE)">通过</el-button>
          <el-button :disabled="submitting" type="danger" link @click="decide(scope.row, Decision.REJECT)">驳回</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-table v-else v-loading="loading" :data="activities" empty-text="暂无处理记录">
      <el-table-column prop="title" label="活动" min-width="220" />
      <el-table-column prop="clubName" label="主办社团" min-width="180" />
      <el-table-column label="当前处理状态" width="140"><template #default="{ row }">{{ activityPhaseLabel(row.auditStatus) }}</template></el-table-column>
      <el-table-column label="最近处理时间" width="180"><template #default="{ row }">{{ formatDateTime(row.lastProcessedAt) }}</template></el-table-column>
      <el-table-column label="操作" width="120"><template #default="{ row }"><el-button type="primary" link @click="openRecord(row)">查看记录</el-button></template></el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
  <el-drawer v-model="detailVisible" title="活动处理记录" size="min(760px, 100%)" @close="closeRecord">
    <el-alert v-if="stateChanged" title="活动状态已变化，请刷新列表" type="warning" :closable="false" />
    <div v-loading="detailLoading">
      <el-alert v-if="detailError" :title="detailError" type="error" :closable="false" />
      <el-button v-if="detailError" @click="loadDetail">重试活动详情</el-button>
      <template v-if="detail">
        <h2>{{ detail.title }}</h2>
        <p>{{ detail.clubName }} · {{ activityPhaseLabel(detail.auditStatus) }}</p>
        <section v-if="detail.auditStatus === 'CANCELLED'">
          <h3>取消说明</h3>
          <p style="white-space: pre-wrap">{{ detail.cancelReason || '—' }}</p>
          <p>取消时间：{{ formatDateTime(detail.cancelledAt) }}</p>
        </section>
      </template>
    </div>
    <ActivityAttachments v-if="detailVisible && selected" :key="selected.id" :activity="selected" />
    <section v-loading="auditLoading">
      <h3>最近一次审核</h3>
      <el-alert v-if="auditError" :title="auditError" type="error" :closable="false" />
      <el-button v-if="auditError" @click="loadAudits">重试审核记录</el-button>
      <el-descriptions v-if="latestAudit" :column="1" border>
        <el-descriptions-item label="结论">{{ latestAudit.decision === 'APPROVE' ? '通过' : '驳回' }}</el-descriptions-item>
        <el-descriptions-item label="审核人">{{ latestAudit.auditorName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="审核时间">{{ formatDateTime(latestAudit.auditedAt) }}</el-descriptions-item>
        <el-descriptions-item label="理由"><span style="white-space: pre-wrap">{{ latestAudit.reason || '—' }}</span></el-descriptions-item>
      </el-descriptions>
      <p v-else-if="latestLoaded">暂无审核记录</p>
    </section>
    <el-collapse v-model="sections">
      <el-collapse-item v-if="auditTotal > 1" title="历次审核记录" name="audits">
        <el-table v-loading="auditLoading" :data="audits">
          <el-table-column label="结论" width="80"><template #default="{ row }">{{ row.decision === 'APPROVE' ? '通过' : '驳回' }}</template></el-table-column>
          <el-table-column prop="auditorName" label="审核人" />
          <el-table-column label="审核时间" width="180"><template #default="{ row }">{{ formatDateTime(row.auditedAt) }}</template></el-table-column>
          <el-table-column prop="reason" label="理由" />
        </el-table>
        <ListPagination v-model:page="auditPage" v-model:size="auditSize" :total="auditTotal" @change="loadAudits" />
      </el-collapse-item>
      <el-collapse-item v-if="detail" title="活动基本信息" name="basic">
        <el-descriptions :column="1" border style="white-space: pre-wrap">
              <el-descriptions-item label="活动安排">{{ detail.description ?? '—' }}</el-descriptions-item>
              <el-descriptions-item label="地点">{{ detail.location ?? '—' }}</el-descriptions-item>
              <el-descriptions-item label="人数上限">{{ detail.capacity ?? '—' }}</el-descriptions-item>
              <el-descriptions-item label="报名开始">{{ formatDateTime(detail.signupStartAt) }}</el-descriptions-item>
              <el-descriptions-item label="报名截止">{{ formatDateTime(detail.signupEndAt) }}</el-descriptions-item>
              <el-descriptions-item label="活动开始">{{ formatDateTime(detail.startAt) }}</el-descriptions-item>
              <el-descriptions-item label="活动结束">{{ formatDateTime(detail.endAt) }}</el-descriptions-item>
        </el-descriptions>
      </el-collapse-item>
    </el-collapse>
    <template #footer><el-button @click="closeRecord">关闭</el-button></template>
  </el-drawer>
</template>

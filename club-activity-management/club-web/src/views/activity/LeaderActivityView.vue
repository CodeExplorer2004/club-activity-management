<script setup>
import { ActivityAuditStatus } from '../../constants/business'

import { validateForm } from '../../utils/formValidation'
import { useSubmission } from '../../composables/useSubmission'
import ListPagination from '../../components/ListPagination.vue'
import ActivityAttachments from '../../components/ActivityAttachments.vue'
import { usePagedList } from '../../composables/usePagedList'
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { activityApi } from '../../api/activity'
import { usePagedOptions } from '../../composables/usePagedOptions'
import { clubApi } from '../../api/club'
import { activityAuditStatusLabel, activityPhaseLabel } from '../../utils/activityPresentation'
import { formatDateTime } from '../../utils/dateTime'

const { submitting, run } = useSubmission()

// 负责人活动管理：草稿与被驳回活动可编辑并提交审核，待审活动可撤回，尚未开始的活动可取消。
const { records: activities, total, page, size, loading, load } = usePagedList(activityApi.leaderList)
const { options: clubs, loading: clubLoading, hasMore: moreClubs, search: searchClubs, more: loadMoreClubs } = usePagedOptions(clubApi.leaderList)
const formVisible = ref(false)
const detailVisible = ref(false)
const editingId = ref(null)
const selectedActivity = ref(null)
const form = reactive({
  clubId: null, title: '', description: '', location: '', capacity: 20,
  signupStartAt: '', signupEndAt: '', startAt: '', endAt: '',
})

function resetForm() {
  Object.assign(form, {
    clubId: null, title: '', description: '', location: '', capacity: 20,
    signupStartAt: '', signupEndAt: '', startAt: '', endAt: '',
  })
}

function openCreate() {
  editingId.value = null
  selectedActivity.value = null
  resetForm()
  searchClubs()
  formVisible.value = true
}

// 编辑时把当前社团直接放入选项，避免额外搜索后原社团不在列表中导致下拉显示为空。
function openEdit(activity) {
  editingId.value = activity.id
  clubs.value = [{ id: activity.clubId, name: activity.clubName }]
  selectedActivity.value = activity
  Object.assign(form, {
    clubId: activity.clubId,
    title: activity.title,
    description: activity.description,
    location: activity.location,
    capacity: activity.capacity,
    signupStartAt: activity.signupStartAt,
    signupEndAt: activity.signupEndAt,
    startAt: activity.startAt,
    endAt: activity.endAt,
  })
  formVisible.value = true
}

function openDetail(activity) {
  selectedActivity.value = activity
  detailVisible.value = true
}

// 新建时提交创建接口生成草稿，编辑时按原 ID 更新；保存后刷新列表。
async function saveActivity() {
  const validationError = validateForm('activity', form)
  if (validationError) { ElMessage.warning(validationError); return }
  return run(async () => {
    if (editingId.value) {
      await activityApi.update(editingId.value, form)
      ElMessage.success('活动修改已保存')
    } else {
      await activityApi.create(form)
      ElMessage.success('活动草稿已创建')
    }
    formVisible.value = false
    await load()
  })
}

async function submit(row) {
  return run(async () => {
    await activityApi.submit(row.id)
    ElMessage.success('已提交管理员审核')
    await load()
  })
}

async function withdraw(row) {
  return run(async () => {
    await activityApi.withdraw(row.id)
    ElMessage.success('已撤回为草稿，可修改后重新提交')
    await load()
  })
}

// 取消活动需要填写原因并提示不可恢复，取消弹窗只是前端确认，不提交请求。
async function cancelActivity(row) {
  return run(async () => {
    let reason
    try {
      const result = await ElMessageBox.prompt('取消后所有有效报名将被取消，且不能恢复。请填写取消原因。', '取消活动', {
        inputType: 'textarea', inputValidator: (value) => Boolean(value?.trim()) && value.length <= 500 || '请填写1到500字取消原因',
      })
      reason = result.value.trim()
    } catch { return }
    await activityApi.cancelActivity(row.id, reason)
    ElMessage.success('活动及其有效报名已取消')
    await load()
  })
}

onMounted(load)
</script>

<template>
  <el-card class="page-card">
    <div class="toolbar">
      <h1 class="page-title" style="margin: 0">活动管理</h1>
      <el-button :disabled="submitting" type="primary" @click="openCreate">创建活动</el-button>
    </div>
    <el-table v-loading="loading" :data="activities" empty-text="暂无活动">
      <el-table-column prop="title" label="活动" min-width="180" />
      <el-table-column prop="clubName" label="社团" width="180" />
      <el-table-column label="审核状态" width="110">
        <template #default="scope">{{ activityAuditStatusLabel(scope.row.auditStatus) }}</template>
      </el-table-column>
      <el-table-column label="活动阶段" width="120">
        <template #default="scope">{{ activityPhaseLabel(scope.row.phase) }}</template>
      </el-table-column>
      <el-table-column label="驳回理由" min-width="220">
        <template #default="scope">{{ scope.row.rejectReason || '—' }}</template>
      </el-table-column>
      <el-table-column prop="cancelReason" label="取消原因" min-width="160" />
      <el-table-column label="操作" width="260" fixed="right">
        <template #default="scope">
          <el-button :disabled="submitting" type="primary" link @click="openDetail(scope.row)">详情与资料</el-button>
          <el-button
            :disabled="submitting"
            v-if="[ActivityAuditStatus.DRAFT, ActivityAuditStatus.REJECTED].includes(scope.row.auditStatus)"
            type="primary"
            link
            @click="openEdit(scope.row)"
          >编辑</el-button>
          <el-button
            :disabled="submitting"
            v-if="[ActivityAuditStatus.DRAFT, ActivityAuditStatus.REJECTED].includes(scope.row.auditStatus)"
            type="success"
            link
            @click="submit(scope.row)"
          >提交审核</el-button>
          <el-button v-if="scope.row.auditStatus === ActivityAuditStatus.PENDING" :disabled="submitting" type="warning" link @click="withdraw(scope.row)">撤回审核</el-button>
          <el-button v-if="scope.row.canCancel" :disabled="submitting" type="danger" link @click="cancelActivity(scope.row)">取消活动</el-button>
        </template>
      </el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>

  <el-dialog v-model="formVisible" :title="editingId ? '编辑活动' : '创建活动'" width="720px">
    <p v-if="!editingId">保存草稿后，可在“详情与资料”中上传策划书。</p>
    <el-alert
      v-if="editingId && selectedActivity?.rejectReason"
      :title="`上次驳回理由：${selectedActivity.rejectReason}`"
      type="warning"
      :closable="false"
      style="margin-bottom: 16px"
    />
    <el-form label-width="180px">
      <el-form-item label="所属社团">
        <el-select filterable remote :remote-method="searchClubs" :loading="clubLoading" v-model="form.clubId" :disabled="Boolean(editingId)" style="width: 100%">
          <el-option v-for="club in clubs" :key="club.id" :label="club.name" :value="club.id" />
          <template #footer><el-button v-if="moreClubs" :loading="clubLoading" @click="loadMoreClubs">加载更多</el-button></template>
        </el-select>
      </el-form-item>
      <el-form-item label="活动名称"><el-input v-model="form.title" /></el-form-item>
      <el-form-item label="活动详情（含流程与安全说明）">
        <el-input v-model="form.description" type="textarea" :rows="5" maxlength="2000" show-word-limit />
      </el-form-item>
      <el-form-item label="活动地点"><el-input v-model="form.location" /></el-form-item>
      <el-form-item label="人数上限"><el-input-number v-model="form.capacity" :min="1" /></el-form-item>
      <el-form-item label="报名开始"><el-date-picker v-model="form.signupStartAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" /></el-form-item>
      <el-form-item label="报名截止"><el-date-picker v-model="form.signupEndAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" /></el-form-item>
      <el-form-item label="活动开始"><el-date-picker v-model="form.startAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" /></el-form-item>
      <el-form-item label="活动结束"><el-date-picker v-model="form.endAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button :disabled="submitting" @click="formVisible = false">取消</el-button>
      <el-button :disabled="submitting" type="primary" :loading="submitting" @click="saveActivity">{{ editingId ? '保存修改' : '保存草稿' }}</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="detailVisible" title="活动详情与资料" width="760px" top="6vh">
    <el-descriptions v-if="selectedActivity" :column="2" border>
      <el-descriptions-item label="活动名称" :span="2">{{ selectedActivity.title }}</el-descriptions-item>
      <el-descriptions-item label="所属社团">{{ selectedActivity.clubName }}</el-descriptions-item>
      <el-descriptions-item label="人数上限">{{ selectedActivity.capacity }}</el-descriptions-item>
      <el-descriptions-item label="活动地点" :span="2">{{ selectedActivity.location }}</el-descriptions-item>
      <el-descriptions-item label="活动详情" :span="2">{{ selectedActivity.description }}</el-descriptions-item>
      <el-descriptions-item label="报名开始">{{ formatDateTime(selectedActivity.signupStartAt) }}</el-descriptions-item>
      <el-descriptions-item label="报名截止">{{ formatDateTime(selectedActivity.signupEndAt) }}</el-descriptions-item>
      <el-descriptions-item label="活动开始">{{ formatDateTime(selectedActivity.startAt) }}</el-descriptions-item>
      <el-descriptions-item label="活动结束">{{ formatDateTime(selectedActivity.endAt) }}</el-descriptions-item>
      <el-descriptions-item v-if="selectedActivity.rejectReason" label="驳回理由" :span="2">
        {{ selectedActivity.rejectReason }}
      </el-descriptions-item>
    </el-descriptions>
    <ActivityAttachments v-if="detailVisible && selectedActivity" :key="selectedActivity.id" :activity="selectedActivity" leader />
  </el-dialog>
</template>

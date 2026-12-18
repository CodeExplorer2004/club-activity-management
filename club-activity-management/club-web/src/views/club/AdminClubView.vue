<script setup>
import EntityImage from '../../components/EntityImage.vue'
import { validateForm } from '../../utils/formValidation'
import { useSubmission } from '../../composables/useSubmission'
import ListPagination from '../../components/ListPagination.vue'
import { usePagedList } from '../../composables/usePagedList'
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { clubApi } from '../../api/club'
import { userApi } from '../../api/user'
import { usePagedOptions } from '../../composables/usePagedOptions'

const { submitting, run } = useSubmission()

const { records: clubs, total, page, size, loading, load } = usePagedList(clubApi.adminList)
const dialogVisible = ref(false)
const editingId = ref(null)
const transferVisible = ref(false)
const transferTarget = ref(null)
const newLeaderId = ref(null)
const form = reactive({ name: '', description: '', leaderUserId: null })
const { options: leaderOptions, loading: leaderLoading, hasMore: moreLeaders, search: searchLeaders, more: loadMoreLeaders } = usePagedOptions(userApi.leaderCandidates)

// 管理端社团管理：同一个表单在新增与编辑间切换，编辑时只提交名称与简介，不提交负责人。
async function createClub() {
  const validationError = validateForm('club', form)
  if (validationError) { ElMessage.warning(validationError); return }
  return run(async () => {
    if (editingId.value) await clubApi.update(editingId.value, { name: form.name, description: form.description })
    else await clubApi.create(form)
    ElMessage.success(editingId.value ? '社团资料已更新' : '社团创建成功')
    dialogVisible.value = false
    Object.assign(form, { name: '', description: '', leaderUserId: null })
    await load()
  })
}

function openCreateDialog() {
  editingId.value = null
  Object.assign(form, { name: '', description: '', leaderUserId: null })
  dialogVisible.value = true
  searchLeaders()
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, { name: row.name, description: row.description, leaderUserId: row.leaderUserId })
  dialogVisible.value = true
}

function openTransfer(row) {
  transferTarget.value = row
  newLeaderId.value = null
  transferVisible.value = true
  searchLeaders()
}
// 交接负责人时先排除原负责人，避免提交与当前相同的负责人。
async function transferLeader() {
  if (!newLeaderId.value || newLeaderId.value === transferTarget.value.leaderUserId) { ElMessage.warning('请选择其他已启用学生'); return }
  return run(async () => {
    await clubApi.transferLeader(transferTarget.value.id, newLeaderId.value)
    transferVisible.value = false
    ElMessage.success('负责人已交接，原负责人已退出该社团')
    await load()
  })
}

async function changeStatus(row) {
  return run(async () => {
    const active = row.status === 'ACTIVE'
    try { await ElMessageBox.confirm(active ? '请确认已在线下完成停办沟通及活动收尾。停用后社团将不再公开展示，负责人无法继续管理。' : '确定重新启用该社团吗？', active ? '停用社团' : '启用社团', { type: 'warning' }) }
    catch { return }
    await clubApi.setStatus(row.id, active ? 'DISABLED' : 'ACTIVE')
    ElMessage.success(active ? '社团已停用' : '社团已启用')
    await load()
  })
}
onMounted(load)
</script>

<template>
  <el-card class="page-card">
    <div class="toolbar">
      <h1 class="page-title" style="margin: 0">社团管理</h1>
      <el-button :disabled="submitting" type="primary" @click="openCreateDialog">新增社团</el-button>
    </div>
    <el-alert title="负责人从已注册且启用的学生中选择；同一名学生可以负责多个社团。" type="info" :closable="false" style="margin-bottom: 14px" />
    <el-table v-loading="loading" :data="clubs">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column label="Logo" width="80"><template #default="{ row }"><EntityImage :src="row.logoUrl" :name="row.name" /></template></el-table-column>
    <el-table-column prop="name" label="名称" width="220" />
      <el-table-column prop="leaderName" label="负责人" width="140" />
      <el-table-column prop="leaderStudentNo" label="负责人学号" width="160" />
      <el-table-column prop="description" label="简介" />
      <el-table-column label="状态" width="100"><template #default="{ row }"><el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'">{{ row.status === 'ACTIVE' ? '启用' : '停用' }}</el-tag></template></el-table-column>
      <el-table-column label="操作" width="280"><template #default="{ row }"><el-button link type="primary" :disabled="submitting" @click="openEdit(row)">编辑资料</el-button><el-button link type="warning" @click="openTransfer(row)" :disabled="submitting || row.status !== 'ACTIVE'">交接负责人</el-button><el-button link :type="row.status === 'ACTIVE' ? 'danger' : 'primary'" :disabled="submitting" @click="changeStatus(row)">{{ row.status === 'ACTIVE' ? '停用' : '启用' }}</el-button></template></el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
  <el-dialog v-model="transferVisible" title="交接负责人" width="520px">
    <p>{{ transferTarget?.name }}：交接后原负责人退出本社团，其在其他社团的身份不变。</p>
    <el-select v-model="newLeaderId" filterable remote clearable :remote-method="searchLeaders" :loading="leaderLoading" placeholder="搜索新负责人的学号或姓名" style="width: 100%">
      <el-option v-for="user in leaderOptions.filter(user => user.id !== transferTarget?.leaderUserId)" :key="user.id" :label="`${user.realName}（${user.studentNo}）`" :value="user.id" />
      <template #footer><el-button v-if="moreLeaders" :loading="leaderLoading" @click="loadMoreLeaders">加载更多</el-button></template>
    </el-select>
    <template #footer><el-button type="primary" :loading="submitting" :disabled="submitting" @click="transferLeader">确认交接</el-button></template>
  </el-dialog>
  <el-dialog v-model="dialogVisible" :title="editingId ? '编辑社团' : '新增社团'" width="520px">
    <el-form label-position="top">
      <el-form-item label="社团名称"><el-input v-model="form.name" /></el-form-item>
      <el-form-item label="社团简介"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
      <el-form-item v-if="!editingId" label="社团负责人">
        <el-select
          v-model="form.leaderUserId"
          filterable
          remote
          clearable
          reserve-keyword
          :remote-method="searchLeaders"
          :loading="leaderLoading"
          placeholder="输入学号或姓名搜索"
          style="width: 100%"
        >
          <el-option
            v-for="user in leaderOptions"
            :key="user.id"
            :label="`${user.realName}（${user.studentNo}）`"
            :value="user.id"
          />
          <template #footer><el-button v-if="moreLeaders" :loading="leaderLoading" @click="loadMoreLeaders">加载更多</el-button></template>
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer><el-button :disabled="submitting" type="primary" :loading="submitting" @click="createClub">{{ editingId ? '保存' : '创建' }}</el-button></template>
  </el-dialog>
</template>

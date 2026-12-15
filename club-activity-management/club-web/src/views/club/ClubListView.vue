<script setup>
import { Role } from '../../constants/business'

import { validateForm } from '../../utils/formValidation'
import { useSubmission } from '../../composables/useSubmission'
import ListPagination from '../../components/ListPagination.vue'
import { usePagedList } from '../../composables/usePagedList'
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { clubApi } from '../../api/club'
import { session } from '../../stores/session'

const { submitting, run } = useSubmission()

const { records: clubs, total, page, size, loading, load } = usePagedList(clubApi.list)
const dialogVisible = ref(false)
const selectedClub = ref(null)
const reason = ref('')

// 社团广场：公开浏览已启用社团，未登录点击申请时提示先登录。
function openApply(club) {
  if (!session.state.token) {
    ElMessage.warning('请先登录')
    return
  }
  selectedClub.value = club
  reason.value = ''
  dialogVisible.value = true
}

async function submitApply() {
  const validationError = validateForm('application', { reason: reason.value })
  if (validationError) { ElMessage.warning(validationError); return }
  return run(async () => {
    await clubApi.apply(selectedClub.value.id, reason.value)
    ElMessage.success('申请已提交')
    dialogVisible.value = false
  })
}

onMounted(load)
</script>

<template>
  <el-card class="page-card">
    <h1 class="page-title">社团广场</h1>
    <el-table v-loading="loading" :data="clubs" empty-text="暂无社团">
      <el-table-column prop="name" label="社团名称" width="220" />
      <el-table-column prop="description" label="简介" />
      <el-table-column label="操作" width="120">
        <template #default="scope">
          <el-button :disabled="submitting" v-if="session.hasRole(Role.STUDENT)" type="primary" link @click="openApply(scope.row)">申请加入</el-button>
          <span v-else-if="session.state.token" class="muted">学生账号可申请</span>
          <el-button :disabled="submitting" v-else type="primary" link @click="openApply(scope.row)">登录后申请</el-button>
        </template>
      </el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>

  <el-dialog v-model="dialogVisible" title="申请加入社团" width="480px">
    <p>申请加入：{{ selectedClub?.name }}</p>
    <el-input v-model="reason" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="请填写申请理由" />
    <template #footer><el-button :disabled="submitting" type="primary" :loading="submitting" @click="submitApply">提交申请</el-button></template>
  </el-dialog>
</template>

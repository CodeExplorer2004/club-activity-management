<script setup>
import { validateForm } from '../../utils/formValidation'
import { useSubmission } from '../../composables/useSubmission'
import ListPagination from '../../components/ListPagination.vue'
import { usePagedList } from '../../composables/usePagedList'
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { clubApi } from '../../api/club'
import { userApi } from '../../api/user'
import { usePagedOptions } from '../../composables/usePagedOptions'

const { submitting, run } = useSubmission()

const { records: clubs, total, page, size, loading, load } = usePagedList(clubApi.adminList)
const dialogVisible = ref(false)
const form = reactive({ name: '', description: '', leaderUserId: null })
const { options: leaderOptions, loading: leaderLoading, hasMore: moreLeaders, search: searchLeaders, more: loadMoreLeaders } = usePagedOptions(userApi.leaderCandidates)

async function createClub() {
  const validationError = validateForm('club', form)
  if (validationError) { ElMessage.warning(validationError); return }
  return run(async () => {
    await clubApi.create(form)
    ElMessage.success('社团创建成功')
    dialogVisible.value = false
    Object.assign(form, { name: '', description: '', leaderUserId: null })
    await load()
  })
}

function openCreateDialog() {
  dialogVisible.value = true
  searchLeaders()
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
      <el-table-column prop="name" label="名称" width="220" />
      <el-table-column prop="leaderName" label="负责人" width="140" />
      <el-table-column prop="leaderStudentNo" label="负责人学号" width="160" />
      <el-table-column prop="description" label="简介" />
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
  <el-dialog v-model="dialogVisible" title="新增社团" width="520px">
    <el-form label-position="top">
      <el-form-item label="社团名称"><el-input v-model="form.name" /></el-form-item>
      <el-form-item label="社团简介"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
      <el-form-item label="社团负责人">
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
    <template #footer><el-button :disabled="submitting" type="primary" :loading="submitting" @click="createClub">创建</el-button></template>
  </el-dialog>
</template>

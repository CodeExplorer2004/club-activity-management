<script setup>
import { onMounted, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { authApi } from '../../api/auth'
import { session } from '../../stores/session'
import { useSubmission } from '../../composables/useSubmission'
import { validateForm } from '../../utils/formValidation'
import { roleNames } from '../../constants/business'

const form = reactive({ realName: '' })
const { submitting, run } = useSubmission()
onMounted(() => run(async () => {
  const { data } = await authApi.me()
  form.realName = data.realName
  session.login(session.state.token, data)
}))
async function save() {
  const error = validateForm('profile', form)
  if (error) { ElMessage.warning(error); return }
  return run(async () => {
    const { data } = await authApi.updateProfile({ realName: form.realName.trim() })
    session.login(session.state.token, data)
    form.realName = data.realName
    ElMessage.success('资料已更新')
  })
}
</script>
<template>
  <el-card class="page-card">
    <h1 class="page-title">个人资料</h1>
    <el-form label-width="100px" style="max-width: 500px" @submit.prevent="save">
      <el-form-item label="账号">{{ session.state.user?.studentNo }}</el-form-item>
      <el-form-item label="角色">{{ session.state.user?.roles.map(role => roleNames[role]).join('、') }}</el-form-item>
      <el-form-item label="姓名"><el-input v-model="form.realName" maxlength="64" show-word-limit /></el-form-item>
      <el-form-item><el-button type="primary" :loading="submitting" :disabled="submitting" @click="save">保存资料</el-button></el-form-item>
    </el-form>
  </el-card>
</template>

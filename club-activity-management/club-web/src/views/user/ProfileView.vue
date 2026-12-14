<script setup>
import { onMounted, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { authApi } from '../../api/auth'
import { session } from '../../stores/session'
import { useSubmission } from '../../composables/useSubmission'
import { validateForm } from '../../utils/formValidation'
import { roleNames } from '../../constants/business'
import { useRouter } from 'vue-router'

const form = reactive({ realName: '' })
const password = reactive({ oldPassword: '', newPassword: '', confirmation: '' })
const router = useRouter()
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
async function changePassword() {
  const error = validateForm('password', password)
  if (error) { ElMessage.warning(error); return }
  return run(async () => {
    await authApi.changePassword({ oldPassword: password.oldPassword, newPassword: password.newPassword })
    Object.assign(password, { oldPassword: '', newPassword: '', confirmation: '' })
    session.logout()
    ElMessage.success('密码已修改，请重新登录')
    await router.replace('/login')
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
    <h2>修改密码</h2>
    <p>修改后所有设备上的登录会话将失效，请使用新密码重新登录。</p>
    <el-form label-width="100px" style="max-width: 500px" @submit.prevent="changePassword">
      <el-form-item label="原密码"><el-input v-model="password.oldPassword" type="password" show-password autocomplete="current-password" /></el-form-item>
      <el-form-item label="新密码"><el-input v-model="password.newPassword" type="password" show-password autocomplete="new-password" /></el-form-item>
      <el-form-item label="确认新密码"><el-input v-model="password.confirmation" type="password" show-password autocomplete="new-password" /></el-form-item>
      <el-form-item><el-button type="primary" :loading="submitting" :disabled="submitting" @click="changePassword">修改密码</el-button></el-form-item>
    </el-form>
  </el-card>
</template>

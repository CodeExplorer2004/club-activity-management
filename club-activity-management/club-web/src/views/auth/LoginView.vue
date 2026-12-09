<script setup>
import { validateForm } from '../../utils/formValidation'
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { http } from '../../utils/http'
import { session } from '../../stores/session'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const form = reactive({ studentNo: '', password: '' })

async function submit() {
  if (loading.value) return
  const validationError = validateForm('login', form)
  if (validationError) { ElMessage.warning(validationError); return }
  loading.value = true
  try {
    const response = await http.post('/auth/login', form)
    session.login(response.data.tokenValue, response.data.user)
    ElMessage.success('登录成功')
    router.push(typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/') && !route.query.redirect.startsWith('//') ? route.query.redirect : '/')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <el-card class="auth-card">
      <h1 class="page-title">登录</h1>
      <el-form label-position="top" @submit.prevent="submit">
        <el-form-item label="学号或管理员账号">
          <el-input v-model="form.studentNo" placeholder="请输入账号" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password />
        </el-form-item>
        <el-button type="primary" :loading="loading" :disabled="loading" style="width: 100%" @click="submit">登录</el-button>
      </el-form>
      <el-button text style="width: 100%; margin-top: 10px" @click="router.push('/register')">注册学生账号</el-button>
    </el-card>
  </div>
</template>

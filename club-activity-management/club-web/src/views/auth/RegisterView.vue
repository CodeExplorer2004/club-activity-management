<script setup>
import { validateForm } from '../../utils/formValidation'
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { http } from '../../utils/http'

const router = useRouter()
const loading = ref(false)
const form = reactive({ studentNo: '', realName: '', password: '' })

// 学生自助注册，成功后跳转登录页，不自动登录。
async function submit() {
  if (loading.value) return
  const validationError = validateForm('register', form)
  if (validationError) { ElMessage.warning(validationError); return }
  loading.value = true
  try {
    await http.post('/auth/register', form)
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '注册失败')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <el-card class="auth-card">
      <h1 class="page-title">学生注册</h1>
      <el-form label-position="top">
        <el-form-item label="学号">
          <el-input
            v-model="form.studentNo"
            maxlength="10"
            inputmode="numeric"
            placeholder="请输入10位数字学号"
          />
        </el-form-item>
        <el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password placeholder="8到32位，包含字母和数字" />
        </el-form-item>
        <el-button type="primary" :loading="loading" :disabled="loading" style="width: 100%" @click="submit">注册</el-button>
      </el-form>
      <el-button text style="width: 100%; margin-top: 10px" @click="router.push('/login')">返回登录</el-button>
    </el-card>
  </div>
</template>

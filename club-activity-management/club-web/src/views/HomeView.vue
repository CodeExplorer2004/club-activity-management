<script setup>
import { Role } from '../constants/business'

import { session } from '../stores/session'

// 首页展示角色说明与当前账号信息；管理员刚调整角色后需要重新登录以刷新权限。
const roleNames = {
  STUDENT: '普通学生',
  LEADER: '社团负责人',
  ADMIN: '系统管理员',
}
</script>

<template>
  <el-card class="page-card">
    <h1 class="page-title">欢迎使用社团活动管理系统</h1>
    <p>系统提供社团申请、活动审批、报名签到和数据统计完整流程。</p>
  </el-card>

  <el-card v-if="session.state.user" class="page-card" style="margin-top: 18px">
    <template #header><strong>当前账号信息</strong></template>
    <el-descriptions :column="2" border>
      <el-descriptions-item label="用户ID">{{ session.state.user.id }}</el-descriptions-item>
      <el-descriptions-item label="姓名">{{ session.state.user.realName }}</el-descriptions-item>
      <el-descriptions-item label="学号/账号">{{ session.state.user.studentNo }}</el-descriptions-item>
      <el-descriptions-item label="当前角色">
        <el-tag
          v-for="role in session.state.user.roles"
          :key="role"
          style="margin-right: 6px"
        >
          {{ roleNames[role] || role }}
        </el-tag>
      </el-descriptions-item>
    </el-descriptions>
    <el-alert
      v-if="session.hasRole(Role.STUDENT) && !session.hasRole(Role.LEADER)"
      title="如果管理员刚把你设置为社团负责人，请退出后重新登录以刷新角色。"
      type="info"
      :closable="false"
      style="margin-top: 14px"
    />
  </el-card>

  <el-card v-else class="page-card" style="margin-top: 18px">
    <el-empty description="登录后可查看账号信息和使用对应角色功能">
      <el-button type="primary" @click="$router.push('/login')">前往登录</el-button>
    </el-empty>
  </el-card>
</template>

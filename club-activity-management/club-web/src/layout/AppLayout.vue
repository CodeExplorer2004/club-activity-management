<script setup>
import EntityImage from '../components/EntityImage.vue'
import { Role } from '../constants/business'

import { useSubmission } from '../composables/useSubmission'
import { watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { notificationState, refreshUnread, resetUnread } from '../stores/notifications'
import { session } from '../stores/session'
import { http } from '../utils/http'

const router = useRouter()
const route = useRoute()
watch(() => session.state.token, () => { resetUnread(); refreshUnread() }, { immediate: true })
watch(() => route.fullPath, refreshUnread)
const { submitting, run } = useSubmission()

async function logout() {
  // 即使注销接口失败也必须清空本地登录态并回到登录页，避免遗留半失效会话。
  return run(async () => {
    try {
      await http.post('/auth/logout')
    } finally {
      session.logout()
      router.push('/login')
    }
  })
}
</script>

<template>
  <el-container class="layout">
    <el-header class="header">
      <strong>社团活动管理系统</strong>
      <div class="header-actions">
        <EntityImage v-if="session.state.user" :src="session.state.user.avatarUrl" :name="session.state.user.realName" :size="32" />
        <el-badge v-if="session.state.token" :value="notificationState.unreadCount" :max="99" :hidden="!notificationState.unreadCount"><el-button text @click="$router.push('/my/notifications')">消息</el-button></el-badge>
        <span v-if="session.state.user">你好，{{ session.state.user.realName }}</span>
        <el-button :disabled="submitting" v-if="session.state.token" text @click="logout">退出登录</el-button>
        <template v-else>
          <el-button text @click="$router.push('/login')">登录</el-button>
          <el-button type="primary" @click="$router.push('/register')">注册</el-button>
        </template>
      </div>
    </el-header>
    <el-container>
      <el-aside width="220px" class="aside">
        <el-menu router :default-active="$route.path">
          <el-menu-item index="/">首页</el-menu-item>
          <el-menu-item index="/clubs">社团广场</el-menu-item>
          <el-menu-item index="/activities">活动广场</el-menu-item>
          <el-menu-item v-if="session.state.token" index="/announcements">通知公告</el-menu-item>
          <el-menu-item v-if="session.state.token" index="/my/profile">个人资料</el-menu-item>
          <el-menu-item v-if="session.state.token" index="/my/notifications">我的消息</el-menu-item>
          <el-menu-item v-if="session.hasRole(Role.STUDENT)" index="/my/registrations">我的活动</el-menu-item>
          <el-menu-item v-if="session.hasRole(Role.STUDENT)" index="/my/reviews">我的评价</el-menu-item>
          <el-menu-item v-if="session.hasRole(Role.STUDENT)" index="/my/join-applications">我的入社申请</el-menu-item>
          <el-menu-item v-if="session.hasRole(Role.STUDENT)" index="/my/clubs">我的社团</el-menu-item>
          <template v-if="session.hasRole(Role.LEADER)">
            <el-menu-item index="/leader/join-applications">入社申请审核</el-menu-item>
            <el-menu-item index="/leader/members">社团成员</el-menu-item>
            <el-menu-item index="/leader/activities">活动管理</el-menu-item>
            <el-menu-item index="/leader/attendance">活动签到</el-menu-item>
            <el-menu-item index="/leader/feedback">活动反馈</el-menu-item>
          </template>
          <template v-if="session.hasRole(Role.ADMIN)">
            <el-menu-item index="/admin/users">用户管理</el-menu-item>
            <el-menu-item index="/admin/clubs">社团管理</el-menu-item>
            <el-menu-item index="/admin/activity-audit">活动审核</el-menu-item>
            <el-menu-item index="/admin/feedback">活动反馈</el-menu-item>
            <el-menu-item index="/admin/dashboard">数据统计</el-menu-item>
          </template>
        </el-menu>
      </el-aside>
      <el-main><router-view /></el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.layout { min-height: 100vh; }
.header { display: flex; align-items: center; justify-content: space-between; background: #fff; border-bottom: 1px solid #e5e7eb; }
.header-actions { display: flex; align-items: center; gap: 12px; }
.aside { background: #fff; border-right: 1px solid #e5e7eb; }
</style>

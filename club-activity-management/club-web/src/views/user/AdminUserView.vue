<script setup>
import { roleNames } from '../../constants/business'

import ListPagination from '../../components/ListPagination.vue'
import { usePagedList } from '../../composables/usePagedList'
import { onMounted, ref } from 'vue'
import { userApi } from '../../api/user'
import { formatDateTime } from '../../utils/dateTime'

// 管理端用户列表：按学号或姓名关键字查询，回车或清空输入框都会触发搜索。
const keyword = ref('')
const { records: users, total, page, size, loading, load, search } = usePagedList((params) => userApi.list({ ...params, keyword: keyword.value }))

onMounted(load)
</script>

<template>
  <el-card class="page-card">
    <div class="toolbar">
      <h1 class="page-title" style="margin: 0">用户管理</h1>
      <div style="display: flex; gap: 10px">
        <el-input
          v-model="keyword"
          clearable
          placeholder="输入学号或姓名"
          style="width: 260px"
          @keyup.enter="search"
          @clear="search"
        />
        <el-button type="primary" @click="search">查询</el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="users" empty-text="暂无注册用户">
      <el-table-column prop="id" label="用户ID" width="90" />
      <el-table-column prop="studentNo" label="学号/账号" width="160" />
      <el-table-column prop="realName" label="姓名" width="140" />
      <el-table-column label="角色" min-width="220">
        <template #default="scope">
          <el-tag v-for="role in scope.row.roles" :key="role" style="margin-right: 6px">
            {{ roleNames[role] || role }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="scope">
          <el-tag :type="scope.row.enabled ? 'success' : 'danger'">
            {{ scope.row.enabled ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="注册时间" width="180">
        <template #default="scope">{{ formatDateTime(scope.row.createdAt) }}</template>
      </el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
</template>

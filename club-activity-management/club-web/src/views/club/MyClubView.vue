<script setup>
import { onMounted } from 'vue'
import { clubApi } from '../../api/club'
import { usePagedList } from '../../composables/usePagedList'
import ListPagination from '../../components/ListPagination.vue'

const { records: clubs, total, page, size, loading, load } = usePagedList(clubApi.myClubs)
onMounted(load)
</script>

<template>
  <el-card class="page-card">
    <div class="toolbar"><h1 class="page-title">我的社团</h1><el-button :loading="loading" @click="load">刷新</el-button></div>
    <el-table v-loading="loading" :data="clubs" empty-text="尚未加入启用社团">
      <el-table-column prop="name" label="社团名称" width="180" />
      <el-table-column prop="description" label="简介" />
      <el-table-column label="社团内身份" width="120"><template #default="{ row }">{{ row.memberRole === 'LEADER' ? '负责人' : '成员' }}</template></el-table-column>
      <el-table-column prop="joinedAt" label="加入时间" width="190" />
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
</template>

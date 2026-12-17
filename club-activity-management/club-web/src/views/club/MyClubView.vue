<script setup>
import ImageEditor from '../../components/ImageEditor.vue'
import EntityImage from '../../components/EntityImage.vue'
import { onMounted } from 'vue'
import { clubApi } from '../../api/club'
import { usePagedList } from '../../composables/usePagedList'
import ListPagination from '../../components/ListPagination.vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useSubmission } from '../../composables/useSubmission'
import { formatDateTime } from '../../utils/dateTime'

const { records: clubs, total, page, size, loading, load, search } = usePagedList(clubApi.myClubs)
const { submitting, run } = useSubmission()
// 普通成员退出社团需二次确认，退出后回到第一页刷新列表。
async function leaveClub(row) {
  return run(async () => {
    try { await ElMessageBox.confirm(`确定退出“${row.name}”吗？活动报名不受影响，再次入社需重新申请。`, '退出社团', { type: 'warning' }) }
    catch { return }
    await clubApi.leave(row.clubId)
    ElMessage.success('已退出社团')
    await search()
  })
}
onMounted(load)
</script>

<template>
  <el-card class="page-card">
    <div class="toolbar"><h1 class="page-title">我的社团</h1><el-button :loading="loading" @click="load">刷新</el-button></div>
    <el-table v-loading="loading" :data="clubs" empty-text="尚未加入启用社团">
      <el-table-column label="Logo" width="80"><template #default="{ row }"><EntityImage :src="row.logoUrl" :name="row.name" /></template></el-table-column>
    <el-table-column prop="name" label="社团名称" width="180" />
      <el-table-column prop="description" label="简介" />
      <el-table-column label="社团内身份" width="120"><template #default="{ row }">{{ row.memberRole === 'LEADER' ? '负责人' : '成员' }}</template></el-table-column>
      <el-table-column prop="joinedAt" label="加入时间" width="190">
        <template #default="{ row }">{{ formatDateTime(row.joinedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="300"><template #default="{ row }"><el-button v-if="row.memberRole !== 'LEADER'" type="danger" link :disabled="submitting" @click="leaveClub(row)">退出社团</el-button><template v-else><ImageEditor :has-image="!!row.logoUrl" :upload="file => clubApi.uploadLogo(row.clubId, file)" :remove="() => clubApi.removeLogo(row.clubId)" @changed="load" /><span class="muted" style="margin-left: 10px">负责人须先交接</span></template></template></el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
</template>

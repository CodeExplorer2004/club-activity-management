<script setup>
import { onMounted, ref, watch } from 'vue'
import { clubApi } from '../../api/club'
import { usePagedList } from '../../composables/usePagedList'
import { usePagedOptions } from '../../composables/usePagedOptions'
import ListPagination from '../../components/ListPagination.vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useSubmission } from '../../composables/useSubmission'
import { formatDateTime } from '../../utils/dateTime'

const clubId = ref(null)
const { submitting, run } = useSubmission()
// 成员列表依赖已选社团：未选社团时返回空分页，切换社团时清空旧成员并重新加载。
const { options: clubs, loading: clubsLoading, hasMore, search: searchClubs, more } = usePagedOptions(clubApi.leaderList)
const { records: members, total, page, size, loading, load, search } = usePagedList((params) => clubId.value
  ? clubApi.members(clubId.value, params) : Promise.resolve({ data: { records: [], total: 0 } }))
watch(clubId, () => { members.value = []; total.value = 0; page.value = 1; load() })
onMounted(() => searchClubs())
// 移除前记住发起操作时的社团 ID，避免确认弹窗期间用户切换社团导致移错人。
async function removeMember(row) {
  const requestedClub = clubId.value
  return run(async () => {
    try { await ElMessageBox.confirm(`确定将“${row.realName}”移出该社团吗？其活动报名不受影响。`, '移除成员', { type: 'warning' }) }
    catch { return }
    await clubApi.removeMember(requestedClub, row.userId)
    ElMessage.success('成员已移除')
    await search()
  })
}
</script>

<template>
  <el-card class="page-card">
    <h1 class="page-title">社团成员</h1>
    <div class="toolbar">
      <el-select v-model="clubId" :loading="clubsLoading" placeholder="选择本人负责的社团" clearable filterable remote :remote-method="searchClubs" style="width: 320px">
        <el-option v-for="club in clubs" :key="club.id" :label="club.name" :value="club.id" />
        <template #footer><el-button v-if="hasMore" :loading="clubsLoading" @click="more">加载更多</el-button></template>
      </el-select>
      <el-button :disabled="!clubId" :loading="loading" @click="load">刷新</el-button>
    </div>
    <el-table v-loading="loading" :data="members" :empty-text="clubId ? '暂无成员' : '请先选择社团'">
      <el-table-column prop="studentNo" label="学号" width="150" />
      <el-table-column prop="realName" label="姓名" />
      <el-table-column label="社团内身份" width="140"><template #default="{ row }">{{ row.memberRole === 'LEADER' ? '负责人' : '成员' }}</template></el-table-column>
      <el-table-column prop="joinedAt" label="加入时间" width="190">
        <template #default="{ row }">{{ formatDateTime(row.joinedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="110"><template #default="{ row }"><el-button v-if="row.memberRole === 'MEMBER'" type="danger" link :disabled="submitting" @click="removeMember(row)">移除成员</el-button></template></el-table-column>
    </el-table>
    <ListPagination v-model:page="page" v-model:size="size" :total="total" @change="load" />
  </el-card>
</template>

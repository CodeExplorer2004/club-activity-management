<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { useSubmission } from '../composables/useSubmission'
// Logo 与头像共用上传交互；父组件传入各自接口，changed 只通知已成功保存的图片引用。
const props = defineProps({ upload: { type: Function, required: true }, remove: { type: Function, required: true }, hasImage: Boolean })
const emit = defineEmits(['changed'])
const { submitting, run } = useSubmission()
// 关闭组件自动上传，先做页面提示性校验，再交给业务接口；后端仍须校验实际文件内容。
async function uploadImage(selected) {
  const file = selected.raw
  if (!file || !['image/png', 'image/jpeg'].includes(file.type) || file.size > 2 * 1024 * 1024) {
    ElMessage.warning('请选择不超过2MB的JPG或PNG图片')
    return
  }
  return run(async () => {
    const { data } = await props.upload(file)
    emit('changed', data)
    ElMessage.success('图片已更新')
  })
}
// 确认取消不调用接口；移除成功用 null 通知父组件恢复默认图。
async function removeImage() {
  return run(async () => {
    try { await ElMessageBox.confirm('确定移除图片并恢复默认头像吗？', '移除图片', { type: 'warning' }) }
    catch { return }
    await props.remove()
    emit('changed', null)
    ElMessage.success('图片已移除')
  })
}
</script>
<template>
  <span class="image-editor">
    <el-upload action="#" accept="image/png,image/jpeg" :auto-upload="false" :show-file-list="false" :disabled="submitting" :on-change="uploadImage"><el-button link type="primary" :loading="submitting" :disabled="submitting">{{ hasImage ? '更换图片' : '上传图片' }}</el-button></el-upload>
    <el-button v-if="hasImage" link type="danger" :disabled="submitting" @click="removeImage">移除</el-button>
  </span>
</template>
<style scoped>
.image-editor { display: inline-flex; align-items: center; gap: 8px; }
</style>

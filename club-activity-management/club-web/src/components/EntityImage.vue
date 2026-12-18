<script setup>
// 社团 Logo 与用户头像共用展示；无图或加载失败时由 el-avatar 插槽显示名称首字。
defineProps({ src: { type: String, default: '' }, name: { type: String, default: '' }, size: { type: Number, default: 40 } })
</script>
<template><el-avatar :src="src || ''" :size="size">{{ name?.trim().slice(0, 1) || '图' }}</el-avatar></template>

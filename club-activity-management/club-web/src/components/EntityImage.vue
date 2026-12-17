<script setup>
defineProps({ src: { type: String, default: '' }, name: { type: String, default: '' }, size: { type: Number, default: 40 } })
</script>
<template><el-avatar :src="src || ''" :size="size">{{ name?.trim().slice(0, 1) || '图' }}</el-avatar></template>

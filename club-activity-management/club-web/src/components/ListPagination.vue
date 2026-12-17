<script setup>
// 通用分页条，页码与每页条数通过 v-model 与父组件双向绑定，变化时触发 change 事件。
defineProps({ total: { type: Number, required: true } })
const page = defineModel('page', { type: Number, required: true })
const size = defineModel('size', { type: Number, required: true })
defineEmits(['change'])
</script>

<template>
  <el-pagination v-model:current-page="page" v-model:page-size="size" :total="total"
    :page-sizes="[10, 20, 50, 100]" layout="total, sizes, prev, pager, next"
    style="margin-top: 18px" @change="$emit('change')" />
</template>

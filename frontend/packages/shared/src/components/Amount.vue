<script setup>
import { fenToYuan } from '../utils'

/**
 * 金额显示：分 -> 元，统一 ¥x.xx（接口设计文档 §1.5 金额以分存储）
 */
defineProps({
  value: { type: [Number, String], required: true },
  color: { type: String, default: '#f56c6c' }
})
</script>

<template>
  <span :style="{ color }"><b>¥{{ fenToYuan(value) }}</b></span>
</template>
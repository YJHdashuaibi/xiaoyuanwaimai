<script setup>
import { computed } from 'vue'
import { mapLabel } from '../enums'

/**
 * 业务枚举状态标签：传入字典映射 + 值，自动渲染 Element Plus tag
 */
const props = defineProps({
  map: { type: Object, required: true },
  value: { type: [String, Number], required: true },
  fallback: { type: String, default: '-' }
})

const info = computed(() => {
  const v = props.value
  if (v === null || v === undefined || v === '') return { label: props.fallback, tag: 'info' }
  return props.map[v] ?? { label: String(v), tag: 'info' }
})
</script>

<template>
  <el-tag :type="info.tag" size="small" effect="light">{{ info.label }}</el-tag>
</template>
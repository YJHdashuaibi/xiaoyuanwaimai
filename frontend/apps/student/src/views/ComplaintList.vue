<script setup>
import { onMounted, reactive, ref } from 'vue'
import { reviewApi, COMPLAINT_STATUS_MAP, COMPLAINT_REASON_MAP, mapLabel } from '@xywm/shared'
import { StatusTag } from '@xywm/fe/components'

/**
 * 我的投诉（FR-08-04，接口清单 57 GET /api/review/complaint/mine）
 */
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10 })

const fetchList = async () => {
  loading.value = true
  try {
    const res = await reviewApi.getMyComplaints({ page: query.page, size: query.size })
    records.value = (res && res.records) || []
    total.value = (res && res.total) || 0
  } catch (e) {
    records.value = []
  } finally {
    loading.value = false
  }
}

onMounted(fetchList)
</script>

<template>
  <div class="complaint-list-page">
    <el-page-header @back="$router.back()">
      <template #content><span class="page-title">我的投诉</span></template>
    </el-page-header>

    <div v-loading="loading" class="list">
      <el-empty v-if="!loading && records.length === 0" description="暂无投诉记录" />
      <el-card v-for="c in records" :key="c.id" class="complaint-card" shadow="never">
        <div class="head">
          <StatusTag :map="COMPLAINT_STATUS_MAP" :value="c.status" />
          <span class="no">{{ c.complaintNo }}</span>
        </div>
        <div class="reason">
          <el-tag size="small" effect="plain">{{ mapLabel(COMPLAINT_REASON_MAP, c.reasonType) }}</el-tag>
          <span class="shop">{{ c.shopName }}</span>
        </div>
        <div class="content">{{ c.content }}</div>
        <div v-if="c.handleResult" class="result">
          <span class="result-label">处理结果：</span>{{ c.handleResult }}（{{ c.handleTime }}）
        </div>
        <div class="time">{{ c.createTime }}</div>
      </el-card>
    </div>
  </div>
</template>

<style scoped>
.complaint-list-page { max-width: 720px; margin: 0 auto; padding: 12px 12px 90px; }
.page-title { font-weight: 600; }
.list { display: flex; flex-direction: column; gap: 10px; margin-top: 12px; }
.complaint-card { cursor: default; box-shadow: var(--shadow-card); }
.head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.no { color: #bbb; font-size: 12px; }
.reason { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; }
.shop { font-size: 14px; }
.content { font-size: 14px; color: #333; margin-bottom: 8px; }
.result { font-size: 13px; color: #67c23a; background: #f0f9eb; border-radius: 6px; padding: 8px; }
.result-label { font-weight: 600; }
.time { color: #bbb; font-size: 12px; margin-top: 8px; }
</style>
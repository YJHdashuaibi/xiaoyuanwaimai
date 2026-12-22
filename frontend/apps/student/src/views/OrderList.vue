<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { orderApi, ORDER_STATUS_MAP, mapLabel, fenToYuanNum } from '@xywm/shared'
import { StatusTag } from '@xywm/fe/components'

/**
 * 我的订单（FR-07-05，接口清单 45 GET /api/order/list）
 * 状态 Tab：全部/PROCESSING进行中/COMPLETED已完成/CANCELLED已取消
 */
const router = useRouter()
const loading = ref(false)
const records = ref([])
const total = ref(0)

const query = reactive({
  status: '',
  page: 1,
  size: 10
})

const tabs = [
  { label: '全部', value: '' },
  { label: '进行中', value: 'PROCESSING' },
  { label: '已完成', value: 'COMPLETED' },
  { label: '已取消', value: 'CANCELLED' }
]

const fetchList = async () => {
  loading.value = true
  try {
    const res = await orderApi.getMyOrderList({
      status: query.status || undefined,
      page: query.page,
      size: query.size
    })
    records.value = (res && res.records) || []
    total.value = (res && res.total) || 0
  } catch (e) {
    records.value = []
  } finally {
    loading.value = false
  }
}

const switchTab = (value) => {
  query.status = value
  query.page = 1
  fetchList()
}

onMounted(fetchList)
</script>

<template>
  <div class="order-list-page">
    <el-page-header @back="router.back()">
      <template #content><span class="page-title">我的订单</span></template>
    </el-page-header>

    <el-tabs v-model="query.status" class="status-tabs" @tab-change="switchTab">
      <el-tab-pane v-for="t in tabs" :key="t.value" :label="t.label" :name="t.value" />
    </el-tabs>

    <div v-loading="loading" class="list">
      <el-empty v-if="!loading && records.length === 0" description="暂无订单">
        <el-button type="primary" @click="router.push('/')">去下单</el-button>
      </el-empty>
      <el-card
        v-for="o in records"
        :key="o.id"
        class="order-card"
        shadow="hover"
        @click="router.push(`/orders/${o.id}`)"
      >
        <div class="order-head">
          <span class="shop">{{ o.shopName }}</span>
          <StatusTag :map="ORDER_STATUS_MAP" :value="o.status" />
        </div>
        <div class="order-dishes">{{ o.dishSummary }}</div>
        <div class="order-foot">
          <span class="time">{{ o.createTime }}</span>
          <span class="total">¥{{ fenToYuanNum(o.totalAmount) }}</span>
        </div>
      </el-card>

      <el-pagination
        v-if="total > query.size"
        v-model:current-page="query.page"
        :page-size="query.size"
        :total="total"
        layout="prev, pager, next"
        class="pager"
        @current-change="fetchList"
      />
    </div>
  </div>
</template>

<style scoped>
.order-list-page { max-width: 720px; margin: 0 auto; padding: 12px 12px 90px; }
.page-title { font-weight: 600; }
.status-tabs { background: #fff; border-radius: var(--radius-lg); padding: 0 12px; box-shadow: var(--shadow-card); }
.list { display: flex; flex-direction: column; gap: 10px; margin-top: 12px; min-height: 200px; }
.order-card { cursor: pointer; transition: transform 0.2s ease, box-shadow 0.2s ease; }
.order-card:hover { transform: translateY(-2px); box-shadow: 0 6px 18px rgba(0, 0, 0, 0.09) !important; }
.order-head { display: flex; justify-content: space-between; align-items: center; }
.shop { font-size: 15px; font-weight: 600; }
.order-dishes { color: #666; font-size: 13px; margin: 8px 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.order-foot { display: flex; justify-content: space-between; align-items: center; }
.time { color: #bbb; font-size: 12px; }
.total { color: var(--brand); font-weight: 600; font-size: 16px; }
.pager { justify-content: center; margin-top: 12px; }
</style>
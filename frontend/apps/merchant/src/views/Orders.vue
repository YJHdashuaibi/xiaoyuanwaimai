<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { orderApi, ORDER_STATUS_MAP, fenToYuanNum } from '@xywm/shared'
import { StatusTag } from '@xywm/fe/components'

/**
 * 商家订单管理（FR-07-03/04，接口清单 49~51）
 * 全部订单列表 + 接单操作
 */
const router = useRouter()
const loading = ref(false)
const records = ref([])
const total = ref(0)

const query = reactive({ status: '', page: 1, size: 10 })
const tabs = [
  { label: '全部', value: '' },
  { label: '待接单', value: 'NEW' },
  { label: '进行中', value: 'PROCESSING' },
  { label: '已完成', value: 'COMPLETED' },
  { label: '已取消', value: 'CANCELLED' }
]

const fetchList = async () => {
  loading.value = true
  try {
    const res = await orderApi.getMerchantOrderList({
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
onMounted(fetchList)

const switchTab = (v) => {
  query.status = v
  query.page = 1
  fetchList()
}

const accept = async (row) => {
  try {
    await orderApi.acceptOrder(row.id)
    fetchList()
  } catch (e) { /* 拦截器已提示 */ }
}
</script>

<template>
  <div class="orders-page">
    <el-card shadow="never">
      <el-tabs :model-value="query.status" @tab-change="switchTab">
        <el-tab-pane v-for="t in tabs" :key="t.value" :label="t.label" :name="t.value" />
      </el-tabs>

      <div v-loading="loading">
        <el-table :data="records" stripe>
          <el-table-column label="订单号" width="210">
            <template #default="{ row }">
              <div class="order-no-cell">
                <el-tag v-if="row.priority === 1" type="warning" effect="dark" size="small" title="会员订单优先配送">优先</el-tag>
                <span class="mono">{{ row.orderNo }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="内容" min-width="200">
            <template #default="{ row }">
              <span>{{ row.dishSummary }}</span>
            </template>
          </el-table-column>
          <el-table-column label="金额" width="110">
            <template #default="{ row }">¥{{ fenToYuanNum(row.totalAmount).toFixed(2) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template #default="{ row }"><StatusTag :map="ORDER_STATUS_MAP" :value="row.status" /></template>
          </el-table-column>
          <el-table-column label="下单时间" width="170">
            <template #default="{ row }">{{ row.createTime }}</template>
          </el-table-column>
          <el-table-column label="操作" width="160">
            <template #default="{ row }">
              <el-button size="small" text type="primary" @click="router.push(`/orders/${row.id}`)">详情</el-button>
              <el-button v-if="row.status === 'PENDING_ACCEPT'" size="small" type="success" @click="accept(row)">接单</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!loading && records.length === 0" description="暂无订单" />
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
    </el-card>
  </div>
</template>

<style scoped>
.mono { font-family: Consolas, monospace; font-size: 13px; }
.order-no-cell { display: flex; align-items: center; gap: 6px; }
.pager { justify-content: flex-end; margin-top: 12px; }
</style>
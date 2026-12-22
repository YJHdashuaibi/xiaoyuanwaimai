<script setup>
import { onMounted, reactive, ref } from 'vue'
import { adminApi, ORDER_STATUS_MAP, fenToYuanNum } from '@xywm/shared'
import { StatusTag } from '@xywm/fe/components'

/**
 * 订单监管（FR-09-04，接口清单 64 GET /api/admin/order，M09）
 * 全平台订单查询：关键字（订单号/手机号）+ 状态 + 按天筛选
 */
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ keyword: '', status: '', date: '', page: 1, size: 10 })

const statusOptions = [
  { label: '全部状态', value: '' },
  { label: '待支付', value: 'PENDING_PAYMENT' },
  { label: '待接单', value: 'PENDING_ACCEPT' },
  { label: '制作中', value: 'PREPARING' },
  { label: '配送中', value: 'DELIVERING' },
  { label: '已完成', value: 'COMPLETED' },
  { label: '已取消', value: 'CANCELLED' }
]

const fetchList = async () => {
  loading.value = true
  try {
    const res = await adminApi.listAdminOrders({
      keyword: query.keyword || undefined,
      status: query.status || undefined,
      date: query.date || undefined,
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

const search = () => {
  query.page = 1
  fetchList()
}
</script>

<template>
  <div class="orders-page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="订单号 / 手机号" clearable style="width: 220px" @keyup.enter="search" @clear="search" />
        <el-select v-model="query.status" style="width: 150px" @change="search">
          <el-option v-for="o in statusOptions" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>
        <el-date-picker v-model="query.date" type="date" value-format="YYYY-MM-DD" placeholder="按天筛选" style="width: 160px" @change="search" />
        <el-button type="primary" @click="search">查询</el-button>
      </div>

      <div v-loading="loading">
        <el-table :data="records" stripe>
          <el-table-column label="订单编号" width="220">
            <template #default="{ row }"><span class="mono">{{ row.orderNo }}</span></template>
          </el-table-column>
          <el-table-column prop="shopName" label="店铺" min-width="150" />
          <el-table-column prop="userPhone" label="下单用户" width="130" />
          <el-table-column label="订单金额" width="110">
            <template #default="{ row }">
              <span class="amount">¥{{ fenToYuanNum(row.totalAmount).toFixed(2) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="120">
            <template #default="{ row }"><StatusTag :map="ORDER_STATUS_MAP" :value="row.status" /></template>
          </el-table-column>
          <el-table-column prop="createTime" label="下单时间" width="170" />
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
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; flex-wrap: wrap; }
.mono { font-family: Consolas, monospace; font-size: 13px; }
.amount { color: #e6a23c; font-weight: 600; }
.pager { justify-content: flex-end; margin-top: 12px; }
</style>
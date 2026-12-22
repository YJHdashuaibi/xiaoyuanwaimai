<script setup>
import { onMounted, ref } from 'vue'
import { adminApi, fenToYuanNum } from '@xywm/shared'

/**
 * 平台运营总览（FR-09-04，接口清单 65 GET /api/admin/statistics/overview）
 */
const loading = ref(false)
const overview = ref(null)

const statCards = ref([
  { key: 'userCount', label: '注册用户', unit: '人', color: '#409eff' },
  { key: 'shopCount', label: '平台商家', unit: '家', color: '#ff7315' },
  { key: 'todayOrderCount', label: '今日订单', unit: '单', color: '#67c23a' },
  { key: 'todayAmount', label: '今日交易额', unit: '元', color: '#e6a23c', money: true }
])

const fetchData = async () => {
  loading.value = true
  try {
    overview.value = await adminApi.getOverview()
  } catch (e) {
    overview.value = {}
  } finally {
    loading.value = false
  }
}
onMounted(fetchData)
</script>

<template>
  <div class="dashboard-page">
    <div v-loading="loading" class="content">
      <div v-if="overview" class="stat-cards">
        <div v-for="c in statCards" :key="c.key" class="stat-card">
          <div class="stat-label">{{ c.label }}</div>
          <div class="stat-value" :style="{ color: c.color }">
            <template v-if="c.money">{{ fenToYuanNum(overview[c.key] ?? 0).toFixed(2) }}</template>
            <template v-else>{{ overview[c.key] ?? 0 }}</template>
            <span class="unit">{{ c.unit }}</span>
          </div>
        </div>
      </div>

      <el-card v-if="overview" class="extra-card" shadow="never">
        <template #header><span>今日运营待办</span></template>
        <div class="todo-list">
          <div class="todo-line">
            <span>待处理投诉</span>
            <span class="todo-num" :class="{ hot: overview.pendingComplaintCount > 0 }">{{ overview.pendingComplaintCount ?? 0 }}</span>
            <el-button size="small" type="primary" class="todo-btn" @click="$router.push('/complaints')">去处理</el-button>
          </div>
          <div class="todo-line">
            <span>待审核事项</span>
            <span class="todo-num" :class="{ hot: overview.pendingAuditCount > 0 }">{{ overview.pendingAuditCount ?? 0 }}</span>
            <el-button size="small" type="primary" class="todo-btn" @click="$router.push('/audit/apply')">去审核</el-button>
          </div>
          <div class="todo-line">
            <span>今日订单量</span>
            <span class="todo-num">{{ overview.todayOrderCount ?? 0 }}</span>
            <el-button size="small" class="todo-btn" @click="$router.push('/orders')">查看订单</el-button>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<style scoped>
.stat-cards { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; }
.stat-card { background: #fff; border-radius: 10px; padding: 18px 20px; }
.stat-label { color: #999; font-size: 13px; }
.stat-value { font-size: 26px; font-weight: 700; margin-top: 8px; }
.unit { font-size: 12px; font-weight: 400; color: #999; margin-left: 2px; }
.extra-card { margin-top: 16px; }
.todo-list { display: flex; flex-direction: column; gap: 14px; }
.todo-line { display: flex; align-items: center; gap: 12px; font-size: 14px; }
.todo-num { color: #999; font-size: 18px; font-weight: 700; }
.todo-num.hot { color: #f56c6c; }
.todo-btn { margin-left: auto; }
</style>
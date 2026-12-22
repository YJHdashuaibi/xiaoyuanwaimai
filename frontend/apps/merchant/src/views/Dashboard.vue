<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { orderApi, shopApi, fenToYuanNum } from '@xywm/shared'

/**
 * 商家工作台（DOC 4.11，接口清单 53 今日营业统计 + 22 我的店铺）
 * FR-07-06 营业统计：今日订单数 / 今日营业额 / 今日售出份数 / 本月售出份数 / 待接单
 */
const router = useRouter()
const stats = ref(null)
const shop = ref(null)
const loading = ref(false)

const statsCards = [
  { key: 'todayOrderCount', label: '今日订单数', unit: '单', color: '#409eff' },
  { key: 'todayAmount', label: '今日营业额', type: 'money', unit: '元', color: '#ff7315' },
  { key: 'todaySales', label: '今日售出份数', unit: '份', color: '#67c23a' },
  { key: 'monthSales', label: '本月售出份数', unit: '份', color: '#e6a23c' }
]

const fetchData = async () => {
  loading.value = true
  try {
    const [statsRes, shopRes] = await Promise.all([
      orderApi.getMerchantOrderStatistics(),
      shopApi.getMyShop()
    ])
    stats.value = statsRes || {}
    shop.value = shopRes
  } catch (e) { /* 拦截器已提示 */ } finally {
    loading.value = false
  }
}
onMounted(fetchData)
</script>

<template>
  <div v-loading="loading" class="dashboard">
    <div v-if="shop" class="shop-banner">
      <div class="banner-left">
        <div class="shop-name">{{ shop.name }}</div>
        <div class="shop-status">
          <el-tag v-if="shop.status === 0" type="danger" size="small">已被禁用</el-tag>
          <el-tag v-else :type="shop.businessStatus === 1 ? 'success' : 'info'" size="small">
            {{ shop.businessStatus === 1 ? '营业中' : '休息中' }}
          </el-tag>
          <el-tag v-if="shop.auditStatus === 'PENDING_REVIEW'" type="warning" size="small">资质复核中</el-tag>
        </div>
      </div>
      <el-button size="small" @click="router.push('/shop')">店铺设置</el-button>
    </div>

    <div v-if="stats" class="stat-cards">
      <div v-for="c in statsCards" :key="c.key" class="stat-card">
        <div class="stat-label">{{ c.label }}</div>
        <div class="stat-value" :style="{ color: c.color }">
          {{ c.type === 'money' ? '¥' + fenToYuanNum(stats[c.key]).toFixed(2) : (stats[c.key] ?? 0) }}
          <span class="stat-unit">{{ c.unit }}</span>
        </div>
      </div>
    </div>

    <el-card v-if="stats" class="action-card" shadow="never">
      <div class="action-line">
        <span>待接单订单</span>
        <span class="action-count" :class="{ hot: stats.pendingAcceptCount > 0 }">{{ stats.pendingAcceptCount }}</span>
        <el-button type="primary" size="small" class="action-btn" @click="router.push('/orders')">去处理</el-button>
      </div>
    </el-card>

    <el-card class="quick-card" shadow="never">
      <template #header><span>快捷操作</span></template>
      <div class="quick-actions">
        <div class="quick-item" @click="$router.push('/menu')">
          <el-icon class="qi-icon qi1"><Dish /></el-icon>
          <span>菜品管理</span>
        </div>
        <div class="quick-item" @click="$router.push('/orders')">
          <el-icon class="qi-icon qi2"><List /></el-icon>
          <span>订单管理</span>
        </div>
        <div class="quick-item" @click="$router.push('/shop')">
          <el-icon class="qi-icon qi3"><Shop /></el-icon>
          <span>店铺设置</span>
        </div>
        <div class="quick-item" @click="$router.push('/apply')">
          <el-icon class="qi-icon qi4"><DocumentChecked /></el-icon>
          <span>入驻状态</span>
        </div>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.dashboard { display: flex; flex-direction: column; gap: 16px; }
.shop-banner { display: flex; justify-content: space-between; align-items: center; background: linear-gradient(135deg, #ff7315, #ff9a3c); color: #fff; border-radius: 10px; padding: 20px 24px; }
.shop-name { font-size: 20px; font-weight: 700; }
.shop-status { display: flex; gap: 8px; margin-top: 8px; }
.stat-cards { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; }
.stat-card { background: #fff; border-radius: 10px; padding: 18px 20px; }
.stat-label { color: #999; font-size: 13px; }
.stat-value { font-size: 26px; font-weight: 700; margin-top: 8px; }
.stat-unit { font-size: 12px; font-weight: 400; color: #999; margin-left: 2px; }
.action-line { display: flex; align-items: center; gap: 12px; font-size: 14px; }
.action-count { color: #999; font-size: 20px; font-weight: 700; }
.action-count.hot { color: #f56c6c; }
.action-btn { margin-left: auto; }
.quick-card :deep(.el-card__header) { font-weight: 600; }
.quick-actions { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; }
.quick-item { display: flex; flex-direction: column; align-items: center; gap: 10px; padding: 20px 0; cursor: pointer; border-radius: 8px; transition: background .2s; }
.quick-item:hover { background: #f5f7fa; }
.qi-icon { font-size: 30px; }
.qi1 { color: #ff7315; }
.qi2 { color: #409eff; }
.qi3 { color: #67c23a; }
.qi4 { color: #e6a23c; }
</style>
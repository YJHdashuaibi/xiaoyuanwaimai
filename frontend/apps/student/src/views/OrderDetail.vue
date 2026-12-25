<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi, ORDER_STATUS_MAP, DELIVERY_TYPE_MAP, mapLabel, fenToYuanNum } from '@xywm/shared'
import { StatusTag } from '@xywm/fe/components'

/**
 * 订单详情（FR-07-04，接口清单 46/47/48）
 * 展示明细、状态时间线；待支付可支付/取消、待接单可取消、配送中可确认收货、已完成可评价/投诉
 */
const route = useRoute()
const router = useRouter()
const orderId = Number(route.params.id)

const order = ref(null)
const loading = ref(false)
const actionLoading = ref(false)

const fetchOrder = async () => {
  loading.value = true
  try {
    order.value = await orderApi.getOrderDetail(orderId)
  } catch (e) {
    ElMessage.error('订单不存在')
  } finally {
    loading.value = false
  }
}

onMounted(fetchOrder)

const canPay = () => order.value?.status === 'PENDING_PAYMENT'
const canCancel = () => ['PENDING_PAYMENT', 'PENDING_ACCEPT'].includes(order.value?.status)
const canReceive = () => order.value?.status === 'DELIVERING'
const canReview = () => order.value?.status === 'COMPLETED'

const handlePay = () => router.push({ path: '/payment', query: { orderNo: order.value.orderNo, orderId: order.value.id } })

const handleCancel = async () => {
  try {
    await ElMessageBox.confirm('确定取消该订单吗？', '取消订单', { type: 'warning', confirmButtonText: '确认取消', cancelButtonText: '再想想' })
  } catch (e) { return }
  actionLoading.value = true
  try {
    await orderApi.cancelOrder(orderId)
    ElMessage.success('订单已取消')
    fetchOrder()
  } catch (e) { /* 拦截器已提示 */ } finally {
    actionLoading.value = false
  }
}

const handleReceive = async () => {
  try {
    await ElMessageBox.confirm('确认已收到餐品？', '确认收货', { type: 'warning' })
  } catch (e) { return }
  actionLoading.value = true
  try {
    await orderApi.completeOrder(orderId)
    ElMessage.success('订单已完成，感谢使用')
    fetchOrder()
  } catch (e) { /* 拦截器已提示 */ } finally {
    actionLoading.value = false
  }
}
</script>

<template>
  <div class="order-detail-page">
    <el-page-header @back="router.back()">
      <template #content><span class="page-title">订单详情</span></template>
    </el-page-header>

    <div v-loading="loading" v-if="order" class="content">
      <!-- 状态/时间线 -->
      <el-card class="status-card" shadow="never">
        <div class="status-head">
          <StatusTag :map="ORDER_STATUS_MAP" :value="order.status" />
          <span class="estimated" v-if="order.estimatedTime">预计送达：{{ order.estimatedTime }}</span>
        </div>
        <el-timeline class="timeline">
          <el-timeline-item v-for="(log, idx) in order.statusLogs" :key="idx" :timestamp="log.time" placement="top">
            {{ mapLabel(ORDER_STATUS_MAP, log.toStatus) }}（由{{ log.operatorType === 'USER' ? '用户' : '商家' }}操作）
          </el-timeline-item>
        </el-timeline>
      </el-card>

      <!-- 配送信息 -->
      <el-card class="section" shadow="never">
        <template #header><span>配送信息</span></template>
        <div class="kv"><span>店铺：</span><span>{{ order.shopName }}</span></div>
        <div class="kv"><span>配送方式：</span><span>{{ mapLabel(DELIVERY_TYPE_MAP, order.deliveryType) }}</span></div>
        <div class="kv"><span>收货人：</span><span>{{ order.receiverName }} {{ order.receiverPhone }}</span></div>
        <div class="kv"><span>收货地址：</span><span>{{ order.receiverAddress }}</span></div>
        <div class="kv" v-if="order.remark"><span>备注：</span><span>{{ order.remark }}</span></div>
      </el-card>

      <!-- 商品明细 -->
      <el-card class="section" shadow="never">
        <template #header><span>商品明细</span></template>
        <div v-for="it in order.items" :key="it.dishId" class="item-row">
          <span>{{ it.dishName }} x{{ it.quantity }}</span>
          <span>¥{{ fenToYuanNum(it.subtotal) }}</span>
        </div>
        <div class="amount-row"><span>小计</span><span>¥{{ fenToYuanNum(order.dishAmount) }}</span></div>
        <div class="amount-row"><span>配送费</span><span>¥{{ fenToYuanNum(order.deliveryFee) }}</span></div>
        <div class="amount-row saving" v-if="order.couponDiscount > 0">
          <span>优惠券（{{ order.couponName }}）</span><span>-¥{{ fenToYuanNum(order.couponDiscount) }}</span>
        </div>
        <div class="amount-row total"><span>实付</span><span>¥{{ fenToYuanNum(order.totalAmount) }}</span></div>
      </el-card>
    </div>

    <!-- 操作栏 -->
    <div v-if="order" class="bottom-bar">
      <template v-if="canCancel()">
        <el-button :loading="actionLoading" @click="handleCancel">取消订单</el-button>
      </template>
      <template v-if="canPay()">
        <el-button type="primary" @click="handlePay">去支付</el-button>
      </template>
      <template v-if="canReceive()">
        <el-button type="primary" :loading="actionLoading" @click="handleReceive">确认收货</el-button>
      </template>
      <template v-if="canReview()">
        <el-button type="success" @click="router.push(`/reviews/${order.id}`)">评价</el-button>
        <el-button @click="router.push(`/complaint/${order.id}`)">投诉</el-button>
      </template>
    </div>
  </div>
</template>

<style scoped>
.order-detail-page { max-width: 720px; margin: 0 auto; padding: 12px 12px 160px; }
.page-title { font-weight: 600; }
.content { display: flex; flex-direction: column; gap: 12px; margin-top: 12px; }
.status-card { padding-bottom: 8px; }
.status-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.estimated { color: #409eff; font-size: 13px; }
.timeline { padding-left: 4px; }
.section :deep(.el-card__header) { font-weight: 600; }
.kv { display: flex; gap: 8px; margin: 6px 0; font-size: 14px; color: #333; }
.kv span:first-child { color: #999; }
.item-row { display: flex; justify-content: space-between; padding: 6px 0; font-size: 14px; }
.amount-row { display: flex; justify-content: space-between; padding: 4px 0; color: #666; font-size: 13px; }
.amount-row.saving { color: #ff7315; }
.amount-row.total { color: #ff7315; font-weight: 600; font-size: 15px; }
.bottom-bar {
  position: fixed; bottom: 68px; left: 50%; transform: translateX(-50%);
  z-index: 99; width: 100%; max-width: 720px;
  display: flex; justify-content: flex-end; align-items: center; gap: 10px;
  padding: 12px 16px; background: #fff; border-top: 1px solid #ebedf0;
}
</style>
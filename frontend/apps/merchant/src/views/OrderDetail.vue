<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { orderApi, ORDER_STATUS_MAP, DELIVERY_TYPE_MAP, mapLabel, fenToYuanNum } from '@xywm/shared'
import { StatusTag } from '@xywm/fe/components'

/**
 * 商家订单详情（接口清单 50/51/52）
 * 展示订单全量信息；待接单可接单、制作中可出餐/配送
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
    order.value = await orderApi.getMerchantOrderDetail(orderId)
  } catch (e) {
    ElMessage.error('订单不存在')
  } finally {
    loading.value = false
  }
}
onMounted(fetchOrder)

const canAccept = () => order.value?.status === 'PENDING_ACCEPT'
const canDeliver = () => order.value?.status === 'PREPARING'
// 自取订单：制作完成后即可进入待取餐；配送单：制作中→配送中。统一调用 deliver 接口，服务端按 deliveryType 流转
const deliverLabel = () => (order.value?.deliveryType === 'SELF_PICKUP' ? '出餐完成' : '开始配送')

const accept = async () => {
  actionLoading.value = true
  try {
    await orderApi.acceptOrder(orderId)
    ElMessage.success('已接单')
    fetchOrder()
  } catch (e) { /* 拦截器已提示 */ } finally {
    actionLoading.value = false
  }
}

const deliver = async () => {
  actionLoading.value = true
  try {
    await orderApi.deliverOrder(orderId)
    ElMessage.success(order.value?.deliveryType === 'SELF_PICKUP' ? '出餐完成' : '已开始配送')
    fetchOrder()
  } catch (e) { /* 拦截器已提示 */ } finally {
    actionLoading.value = false
  }
}
</script>

<template>
  <div class="order-detail-page">
    <el-page-header @back="$router.back()">
      <template #content>
        <span class="page-title">
          订单详情
          <StatusTag :map="ORDER_STATUS_MAP" :value="order?.status" />
        </span>
      </template>
    </el-page-header>

    <div v-loading="loading" v-if="order" class="content">
      <el-card class="section" shadow="never">
        <template #header><span>订单信息</span></template>
        <div class="kv"><span>订单号：</span><span class="mono">{{ order.orderNo }}</span></div>
        <div class="kv"><span>下单时间：</span><span>{{ order.createTime }}</span></div>
        <div class="kv"><span>配送方式：</span><span>{{ mapLabel(DELIVERY_TYPE_MAP, order.deliveryType) }}</span></div>
        <div class="kv" v-if="order.remark"><span>备注：</span><span>{{ order.remark }}</span></div>
      </el-card>

      <el-card class="section" shadow="never">
        <template #header><span>客户信息</span></template>
        <div class="kv"><span>收货人：</span><span>{{ order.receiverName }} {{ order.receiverPhone }}</span></div>
        <div class="kv"><span>收货地址：</span><span>{{ order.receiverAddress }}</span></div>
      </el-card>

      <el-card class="section" shadow="never">
        <template #header><span>商品明细</span></template>
        <div v-for="it in order.items" :key="it.dishId" class="item-row">
          <span>{{ it.dishName }} x{{ it.quantity }}</span>
          <span>¥{{ fenToYuanNum(it.subtotal).toFixed(2) }}</span>
        </div>
        <el-divider />
        <div class="amount-row"><span>小计</span><span>¥{{ fenToYuanNum(order.dishAmount).toFixed(2) }}</span></div>
        <div class="amount-row"><span>配送费</span><span>¥{{ fenToYuanNum(order.deliveryFee).toFixed(2) }}</span></div>
        <div class="amount-row total"><span>实付</span><span>¥{{ fenToYuanNum(order.totalAmount).toFixed(2) }}</span></div>
      </el-card>

      <el-card v-if="order.statusLogs && order.statusLogs.length" class="section" shadow="never">
        <template #header><span>状态时间线</span></template>
        <el-timeline>
          <el-timeline-item v-for="(log, idx) in order.statusLogs" :key="idx" :timestamp="log.time" placement="top">
            {{ mapLabel(ORDER_STATUS_MAP, log.toStatus) }}（{{ log.operatorType === 'USER' ? '用户' : '商家' }}操作）
          </el-timeline-item>
        </el-timeline>
      </el-card>
    </div>

    <div v-if="order" class="bottom-bar">
      <el-button @click="router.back()">返回</el-button>
      <el-button v-if="canAccept()" type="success" :loading="actionLoading" @click="accept">接单</el-button>
      <el-button v-if="canDeliver()" type="primary" :loading="actionLoading" @click="deliver">{{ deliverLabel() }}</el-button>
    </div>
  </div>
</template>

<style scoped>
.order-detail-page { min-height: 400px; }
.page-title { display: inline-flex; align-items: center; gap: 10px; font-weight: 600; }
.content { display: flex; flex-direction: column; gap: 12px; margin-top: 14px; }
.section :deep(.el-card__header) { font-weight: 600; }
.kv { display: flex; gap: 8px; margin: 6px 0; font-size: 14px; color: #333; }
.kv span:first-child { color: #999; }
.mono { font-family: Consolas, monospace; }
.item-row { display: flex; justify-content: space-between; padding: 6px 0; font-size: 14px; }
.amount-row { display: flex; justify-content: space-between; padding: 4px 0; color: #666; font-size: 13px; }
.amount-row.total { color: #ff7315; font-weight: 600; font-size: 15px; }
.bottom-bar { position: sticky; bottom: 0; display: flex; justify-content: flex-end; gap: 10px; margin-top: 16px; padding: 12px; background: #fff; border-radius: 8px; }
</style>
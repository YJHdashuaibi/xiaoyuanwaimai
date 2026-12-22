<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { reviewApi, orderApi, fenToYuanNum } from '@xywm/shared'

/**
 * 订单评价（FR-08-01，接口清单 54 POST /api/review）
 * 仅已完成订单可评价；校验由服务端 1602 拦截
 */
const route = useRoute()
const router = useRouter()
const orderId = Number(route.params.orderId)

const order = ref(null)
const form = ref({ rating: 5, content: '' })
const submitting = ref(false)

onMounted(async () => {
  try {
    order.value = await orderApi.getOrderDetail(orderId)
  } catch (e) {
    ElMessage.error('订单不存在')
  }
})

const handleSubmit = async () => {
  if (!form.value.content) {
    ElMessage.warning('请填写评价内容')
    return
  }
  submitting.value = true
  try {
    await reviewApi.submitReview({ orderId, rating: form.value.rating, content: form.value.content })
    ElMessage.success('评价成功，感谢反馈')
    router.back()
  } catch (e) { /* 拦截器已提示 */ } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="review-page">
    <el-page-header @back="router.back()">
      <template #content><span class="page-title">订单评价</span></template>
    </el-page-header>

    <el-card class="review-card" shadow="never">
      <div v-if="order" class="order-line">
        <span>{{ order.shopName }}</span>
        <span>¥{{ fenToYuanNum(order.totalAmount) }}</span>
      </div>
      <el-divider />
      <div class="rate-line">
        <span class="label">评分：</span>
        <el-rate v-model="form.rating" :max="5" />
      </div>
      <el-input
        v-model="form.content"
        type="textarea"
        :rows="5"
        maxlength="500"
        show-word-limit
        placeholder="聊聊餐品和服务体验吧…"
      />
      <el-button type="primary" size="large" class="submit-btn" :loading="submitting" @click="handleSubmit">提交评价</el-button>
    </el-card>
  </div>
</template>

<style scoped>
.review-page { max-width: 720px; margin: 0 auto; padding: 12px; }
.page-title { font-weight: 600; }
.review-card { margin-top: 12px; padding: 8px; }
.order-line { display: flex; justify-content: space-between; font-size: 14px; color: #333; }
.rate-line { display: flex; align-items: center; gap: 8px; margin: 12px 0; }
.label { color: #666; }
.submit-btn { width: 100%; margin-top: 16px; }
</style>
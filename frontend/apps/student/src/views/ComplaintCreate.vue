<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { reviewApi, orderApi, COMPLAINT_REASON_MAP } from '@xywm/shared'
import { ImageUpload } from '@xywm/fe/components'

/**
 * 提交投诉（FR-08-02，接口清单 56 POST /api/review/complaint）
 * 关联订单（可选）：从订单进入时预填 orderId；商店由订单或选择决定
 */
const route = useRoute()
const router = useRouter()
const orderId = route.params.orderId ? Number(route.params.orderId) : null

const order = ref(null)
const form = ref({
  shopId: null,
  reasonType: 'SERVICE',
  content: '',
  images: []
})

const reasonOptions = Object.entries(COMPLAINT_REASON_MAP).map(([v, i]) => ({ value: v, label: i.label }))
const submitting = ref(false)

const shopName = computed(() => (order.value ? order.value.shopName : ''))

onMounted(async () => {
  if (orderId) {
    try {
      order.value = await orderApi.getOrderDetail(orderId)
      form.value.shopId = order.value.shopId
    } catch (e) {
      ElMessage.error('订单不存在')
    }
  }
})

const addImage = (url) => {
  if (url && form.value.images.length < 5) form.value.images.push(url)
}
const removeImage = (idx) => form.value.images.splice(idx, 1)

const handleSubmit = async () => {
  if (!form.value.shopId) {
    ElMessage.warning('请选择被投诉店铺或关联订单')
    return
  }
  if (!form.value.content.trim()) {
    ElMessage.warning('请填写投诉描述')
    return
  }
  submitting.value = true
  try {
    await reviewApi.submitComplaint({
      shopId: form.value.shopId,
      orderId: orderId || undefined,
      reasonType: form.value.reasonType,
      content: form.value.content.trim(),
      images: form.value.images.length ? form.value.images : undefined
    })
    ElMessage.success('投诉已提交，平台将尽快受理')
    router.push('/complaints')
  } catch (e) { /* 拦截器已提示 */ } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="complaint-page">
    <el-page-header @back="router.back()">
      <template #content><span class="page-title">提交投诉</span></template>
    </el-page-header>

    <el-card class="complaint-card" shadow="never">
      <div v-if="order" class="order-line">{{ shopName }}（关联订单 {{ order.orderNo }}）</div>
      <el-form label-position="top">
        <el-form-item label="投诉类型">
          <el-select v-model="form.reasonType" style="width: 100%">
            <el-option v-for="r in reasonOptions" :key="r.value" :label="r.label" :value="r.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="投诉描述">
          <el-input v-model="form.content" type="textarea" :rows="5" maxlength="500" show-word-limit placeholder="请描述问题详情…" />
        </el-form-item>
        <el-form-item label="上传凭证（截图，最多5张）">
          <div class="image-uploader">
            <ImageUpload v-if="form.images.length < 5" @update:modelValue="addImage" :width="90" :height="90" />
            <div v-for="(img, idx) in form.images" :key="idx" class="uploaded-img">
              <el-image :src="img" fit="cover" style="width:90px;height:90px;border-radius:6px" />
              <el-icon class="remove-icon" @click="removeImage(idx)"><CircleCloseFilled /></el-icon>
            </div>
          </div>
        </el-form-item>
      </el-form>
      <el-button type="danger" size="large" class="submit-btn" :loading="submitting" @click="handleSubmit">提交投诉</el-button>
    </el-card>
  </div>
</template>

<style scoped>
.complaint-page { max-width: 720px; margin: 0 auto; padding: 12px; }
.page-title { font-weight: 600; }
.complaint-card { margin-top: 12px; padding: 8px; }
.order-line { font-size: 14px; color: #333; margin-bottom: 12px; }
.image-uploader { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
.uploaded-img { position: relative; }
.remove-icon { position: absolute; top: -8px; right: -8px; background: #fff; border-radius: 50%; cursor: pointer; color: #f56c6c; }
.submit-btn { width: 100%; margin-top: 4px; }
</style>
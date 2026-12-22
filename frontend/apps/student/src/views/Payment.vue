<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { orderApi, fenToYuanNum } from '@xywm/shared'

/**
 * 模拟支付（FR-06-05，接口清单 44 POST /api/payment/pay）
 * 流程：勾选支付方式 → 点击「确认使用此支付方式」→ 弹出支付密码框 → 输入 123456 完成支付
 * 入参：orderNo + payPassword（固定 123456）；成功：PENDING_PAYMENT → PENDING_ACCEPT
 * 钱包：GET /api/payment/wallet，演示余额恒定充足，不做真实扣减
 */
const route = useRoute()
const router = useRouter()
const paying = ref(false)
const order = ref(null)
const wallet = ref({ balance: 0 })
const payMethod = ref('')          // 当前勾选的支付方式
const payPassword = ref('')        // 弹出框中的支付密码
const pwdDialogVisible = ref(false)

const orderNo = route.query.orderNo
const orderId = route.query.orderId

onMounted(async () => {
  try {
    if (!orderId) throw new Error('no order')
    order.value = await orderApi.getOrderDetail(orderId)
    wallet.value = await orderApi.getMockWallet()
  } catch (e) {
    ElMessage.error('订单不存在')
  }
})

const confirmPayMethod = () => {
  if (!payMethod.value) {
    ElMessage.warning('请先勾选支付方式')
    return
  }
  pwdDialogVisible.value = true
}

const handlePay = async () => {
  if (!/^\d{6}$/.test(payPassword.value)) {
    ElMessage.warning('请输入 6 位数字支付密码')
    return
  }
  paying.value = true
  try {
    await orderApi.payOrder({ orderNo, payPassword: payPassword.value })
    ElMessage.success('支付成功')
    router.replace({ path: `/orders/${orderId}` })
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    paying.value = false
  }
}
</script>

<template>
  <div class="payment-page">
    <el-page-header @back="router.back()">
      <template #content><span class="page-title">收银台</span></template>
    </el-page-header>

    <div class="pay-card">
      <div v-if="order" class="order-info">
        <div class="pay-tip">订单金额</div>
        <div class="pay-amount">¥{{ fenToYuanNum(order.totalAmount) }}</div>
        <div class="order-no">订单号：{{ order.orderNo }}</div>
        <div class="shop-name">店铺：{{ order.shopName }}</div>
      </div>

      <div class="pay-method">
        <el-radio-group v-model="payMethod">
          <el-radio :value="'balance'" border size="large">
            <el-icon><Wallet /></el-icon> 模拟支付通道（余额/模拟）
          </el-radio>
        </el-radio-group>
        <div class="balance-tip">
          模拟余额：¥{{ fenToYuanNum(wallet.balance) }}（演示环境余额充足，不真实扣减）
        </div>
      </div>

      <el-button type="primary" size="large" class="pay-btn" :loading="paying" :disabled="!order" @click="confirmPayMethod">
        确认使用此支付方式支付
      </el-button>
    </div>

    <!-- 确认支付方式后弹出支付密码框 -->
    <el-dialog v-model="pwdDialogVisible" title="输入支付密码" width="340px" align-center>
      <div class="dialog-amount">¥{{ order ? fenToYuanNum(order.totalAmount) : '0.00' }}</div>
      <el-input
        v-model="payPassword"
        type="password"
        show-password
        maxlength="6"
        placeholder="请输入 6 位数字支付密码"
        class="dialog-pwd"
      />
      <div class="dialog-tip">演示支付密码：123456</div>
      <template #footer>
        <el-button @click="pwdDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="paying" @click="handlePay">确认支付</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.payment-page { max-width: 720px; margin: 0 auto; padding: 12px; }
.page-title { font-weight: 600; }
.pay-card { margin-top: 16px; background: #fff; border-radius: 10px; padding: 28px 20px; text-align: center; }
.pay-tip { color: #999; font-size: 13px; }
.pay-amount { color: #ff7315; font-size: 36px; font-weight: 700; margin: 8px 0 16px; }
.order-no, .shop-name { color: #666; font-size: 13px; margin: 4px 0; }
.pay-method { margin: 24px auto 20px; display: flex; flex-direction: column; align-items: center; gap: 8px; }
.balance-tip { color: #888; font-size: 12px; }
.pay-btn { width: 80%; max-width: 320px; }
.dialog-amount { text-align: center; color: #ff7315; font-size: 28px; font-weight: 700; margin-bottom: 14px; }
.dialog-pwd { text-align: center; }
.dialog-tip { text-align: center; font-size: 12px; color: #b59a3e; margin-top: 6px; }
</style>
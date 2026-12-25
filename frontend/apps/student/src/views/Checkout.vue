<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { marketApi, orderApi, authApi, couponApi, memberApi, genOrderNo, fenToYuanNum, DELIVERY_TYPE_MAP } from '@xywm/shared'

/**
 * 提交订单（FR-06-03/04，接口清单 43；B-05 支持满减券抵扣）
 * 从购物车取所选店铺商品 → 选地址 → 可选满减券（券门槛按菜金判定）→ 提交通道（幂等键 orderNo）
 */
const router = useRouter()
const loading = ref(false)
const submitting = ref(false)

const cart = ref([])
const addresses = ref([])
const currentShop = ref(null)
const coupons = ref([])
const selectedCouponId = ref(0)
const form = ref({
  shopId: null,
  addressId: null,
  remark: '',
  deliveryType: 'SELF_DELIVERY'
})

const onMountedData = async () => {
  loading.value = true
  try {
    const [cartData, addrData] = await Promise.all([
      marketApi.getCart(),
      authApi.getAddressList()
    ])
    cart.value = cartData || []
    addresses.value = addrData || []
    // 会员状态（B-10）：非会员不可使用会员专享券
    memberApi.getMyMember().then((m) => { memberInfo.value = m }).catch(() => {})
    if (cart.value.length) {
      form.value.shopId = cart.value[0].shopId
      const [shop, couponList] = await Promise.all([
        marketApi.getShopDetail(form.value.shopId),
        couponApi.getShopCoupons(form.value.shopId).catch(() => [])
      ])
      currentShop.value = shop
      coupons.value = couponList || []
    }
    const def = addresses.value.find((a) => a.defaultFlag === 1)
    form.value.addressId = def ? def.id : (addresses.value[0]?.id ?? null)
  } catch (e) {
    ElMessage.error('加载下单信息失败')
  } finally {
    loading.value = false
  }
}

const deliveryTypes = Object.entries(DELIVERY_TYPE_MAP).map(([v, i]) => ({ value: v, label: i.label }))

onMounted(onMountedData)

const currentGroup = computed(() => cart.value.find((g) => g.shopId === form.value.shopId) || cart.value[0] || null)
const dishAmount = computed(() => {
  if (!currentGroup.value) return 0
  return currentGroup.value.items.reduce((s, i) => s + i.dishPrice * i.quantity, 0)
})
const deliveryFee = computed(() => (form.value.deliveryType === 'SELF_PICKUP' ? 0 : (currentShop.value?.deliveryFee || 0)))
// 券门槛按菜品金额 dishAmount 判定（与后端 requireUsableCoupon 一致），未达门槛的券禁用
const selectedCoupon = computed(() => coupons.value.find((c) => c.id === selectedCouponId.value) || null)
const couponDiscount = computed(() => {
  if (!selectedCoupon.value) return 0
  return Math.min(selectedCoupon.value.discount, dishAmount.value + deliveryFee.value)
})
const totalAmount = computed(() => dishAmount.value + deliveryFee.value - couponDiscount.value)

const submitOrder = async () => {
  if (!form.value.addressId) {
    ElMessage.warning('请先选择收货地址')
    return
  }
  if (!currentGroup.value) {
    ElMessage.warning('购物车为空')
    return
  }
  submitting.value = true
  try {
    const order = await orderApi.submitOrder({
      orderNo: genOrderNo(),
      shopId: form.value.shopId,
      addressId: form.value.addressId,
      remark: form.value.remark || undefined,
      deliveryType: form.value.deliveryType,
      // B-05：selectedCouponId=0 表示不使用优惠券
      couponId: selectedCouponId.value > 0 ? selectedCouponId.value : undefined,
      items: currentGroup.value.items.map((i) => ({ dishId: i.dishId, quantity: i.quantity }))
    })
    // 下单成功跳支付页
    router.push({ path: '/payment', query: { orderNo: order.orderNo, orderId: order.id } })
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="checkout-page">
    <el-page-header @back="router.back()">
      <template #content><span class="page-title">确认订单</span></template>
    </el-page-header>

    <div v-loading="loading">
      <!-- 收货地址 -->
      <el-card class="section" shadow="never">
        <template #header><span>收货地址</span></template>
        <div v-if="addresses.length">
          <el-radio-group v-model="form.addressId" class="address-group">
            <el-radio v-for="a in addresses" :key="a.id" :value="a.id" border class="address-item">
              {{ a.receiverName }} {{ a.receiverPhone }}<br />
              <span class="detail">{{ a.detail }}</span>
              <el-tag v-if="a.defaultFlag === 1" size="small" type="warning" class="default-tag">默认</el-tag>
            </el-radio>
          </el-radio-group>
        </div>
        <el-empty v-else description="暂无收货地址" :image-size="60">
          <el-button type="primary" size="small" @click="router.push('/addresses')">去添加</el-button>
        </el-empty>
      </el-card>

      <!-- 配送方式 -->
      <el-card class="section" shadow="never">
        <template #header><span>配送方式</span></template>
        <el-radio-group v-model="form.deliveryType">
          <el-radio v-for="t in deliveryTypes" :key="t.value" :value="t.value" border>{{ t.label }}</el-radio>
        </el-radio-group>
        <div class="fee-tip" v-if="form.deliveryType === 'SELF_PICKUP'">自取免配送费</div>
      </el-card>

      <!-- 优惠券（B-05：满减券可选其一） -->
      <el-card v-if="coupons.length" class="section" shadow="never">
        <template #header><span>优惠券</span></template>
        <el-radio-group v-model="selectedCouponId" class="coupon-group">
          <el-radio :value="0" border class="coupon-item">不使用优惠券</el-radio>
          <el-radio v-for="c in coupons" :key="c.id" :value="c.id" border class="coupon-item"
            :disabled="c.threshold > dishAmount">
            <div class="coupon-row">
              <span class="coupon-name">{{ c.name }}</span>
              <span class="coupon-rule"><b>¥{{ fenToYuanNum(c.discount) }}</b>
                {{ c.threshold > 0 ? `满 ¥${fenToYuanNum(c.threshold)} 可用` : '无门槛' }}</span>
            </div>
            <div v-if="c.threshold > dishAmount" class="coupon-tip">
              还差 ¥{{ fenToYuanNum(c.threshold - dishAmount) }} 可用
            </div>
          </el-radio>
        </el-radio-group>
      </el-card>

      <!-- 商品明细 -->
      <el-card class="section" shadow="never">
        <template #header><span>商品明细（{{ currentGroup?.shopName || '购物车' }}）</span></template>
        <div v-if="currentGroup">
          <div v-for="item in currentGroup.items" :key="item.id" class="item-row">
            <span class="item-name">{{ item.dishName }}</span>
            <span>x{{ item.quantity }}</span>
            <span class="item-amount">¥{{ fenToYuanNum(item.dishPrice * item.quantity) }}</span>
          </div>
          <div class="amount-row">
            <span>小计</span>
            <span>¥{{ fenToYuanNum(dishAmount) }}</span>
          </div>
          <div class="amount-row">
            <span>配送费</span>
            <span>¥{{ fenToYuanNum(deliveryFee) }}</span>
          </div>
          <div class="amount-row saving" v-if="couponDiscount > 0">
            <span>优惠券（{{ selectedCoupon.name }}）</span>
            <span>-¥{{ fenToYuanNum(couponDiscount) }}</span>
          </div>
        </div>
        <el-empty v-else description="购物车为空" :image-size="60" />
      </el-card>

      <!-- 备注 -->
      <el-card class="section" shadow="never">
        <template #header><span>订单备注</span></template>
        <el-input v-model="form.remark" placeholder="如：不要辣、少冰" maxlength="200" show-word-limit />
      </el-card>
    </div>

    <div class="bottom-bar">
      <div class="total">
        合计：<span class="amt">¥{{ fenToYuanNum(totalAmount) }}</span>
      </div>
      <el-button type="primary" size="large" :loading="submitting" :disabled="!currentGroup || !form.addressId" @click="submitOrder">提交订单</el-button>
    </div>
  </div>
</template>

<style scoped>
.checkout-page { max-width: 720px; margin: 0 auto; padding: 12px 12px 160px; }
.page-title { font-weight: 600; }
.section { margin-top: 12px; }
.address-group { display: flex; flex-direction: column; gap: 8px; width: 100%; }
.address-item { height: auto; padding: 10px; line-height: 1.6; white-space: normal; }
.detail { color: #666; font-size: 13px; }
.default-tag { margin-left: 4px; }
.fee-tip { color: #67c23a; font-size: 12px; margin-top: 8px; }
.coupon-group { display: flex; flex-direction: column; gap: 8px; width: 100%; }
.coupon-item { height: auto; padding: 10px; line-height: 1.6; white-space: normal; }
.coupon-item :deep(.el-radio__label) { white-space: normal; }
.coupon-row { display: flex; align-items: center; justify-content: space-between; gap: 12px; width: 100%; }
.coupon-name { font-weight: 500; display: flex; align-items: center; gap: 6px; }
.coupon-rule b { color: #ff7315; margin-right: 4px; }
.coupon-tip { color: #999; font-size: 12px; }
.amount-row.saving { color: #ff7315; }
.item-row { display: flex; align-items: center; justify-content: space-between; padding: 6px 0; font-size: 14px; }
.item-name { flex: 1; }
.item-amount { color: #333; font-weight: 500; }
.amount-row { display: flex; justify-content: space-between; padding: 4px 0; color: #666; font-size: 13px; }
.bottom-bar {
  position: fixed; bottom: 68px; left: 50%; transform: translateX(-50%);
  z-index: 99; width: 100%; max-width: 720px;
  display: flex; justify-content: flex-end; align-items: center; gap: 16px;
  padding: 12px 16px; background: #fff; border-top: 1px solid #ebedf0;
}
.total { margin-right: auto; font-size: 14px; }
.amt { color: #ff7315; font-size: 20px; font-weight: 600; }
</style>
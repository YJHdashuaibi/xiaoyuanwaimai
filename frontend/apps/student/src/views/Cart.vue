<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { marketApi, fenToYuanNum } from '@xywm/shared'

/**
 * 购物车（FR-06-01/02，接口清单 38~42）
 * 按店铺分组展示，支持改数量/删除/清空
 */
const router = useRouter()
const loading = ref(false)
const cart = ref([]) // 按店铺分组：{shopId, shopName, items:[{shopId, shopName, dishId, dishName, dishImageUrl, price, quantity, subtotal}]}

const fetchCart = async () => {
  loading.value = true
  try {
    const data = await marketApi.getCart() || []
    cart.value = data
  } catch (e) {
    cart.value = []
  } finally {
    loading.value = false
  }
}

const totalAmount = ref(0)
const countTotal = () => {
  totalAmount.value = cart.value.reduce((s, g) => s + g.items.reduce((ss, i) => ss + (i.dishPrice * i.quantity), 0), 0)
}

const changeQty = async (item, delta) => {
  const newQty = item.quantity + delta
  if (newQty <= 0) return removeItem(item)
  try {
    await marketApi.updateCartItem(item.id, { quantity: newQty })
    item.quantity = newQty
    countTotal()
  } catch (e) { /* 拦截器已提示 */ }
}

const removeItem = async (item) => {
  try {
    await marketApi.deleteCartItem(item.id)
    fetchCart()
  } catch (e) { /* 拦截器已提示 */ }
}

const clearAll = async () => {
  try {
    await ElMessageBox.confirm('确定清空购物车吗？', '提示', { type: 'warning' })
  } catch (e) { return }
  try {
    await marketApi.clearCart()
    fetchCart()
  } catch (e) { /* 拦截器已提示 */ }
}

onMounted(async () => {
  await fetchCart()
  countTotal()
})

const goCheckout = () => {
  if (cart.value.length === 0) return
  router.push('/checkout')
}
</script>

<template>
  <div class="cart-page">
    <el-page-header @back="router.back()">
      <template #content><span class="page-title">购物车</span></template>
    </el-page-header>

    <div v-loading="loading" class="cart-body">
      <el-empty v-if="!loading && cart.length === 0" description="购物车还是空的，去逛逛吧">
        <el-button type="primary" @click="router.push('/')">去逛商家</el-button>
      </el-empty>

      <el-card v-for="group in cart" :key="group.shopId" class="cart-group" shadow="never">
        <template #header>
          <div class="group-header">
            <span class="shop-name">{{ group.shopName }}</span>
            <span class="group-total">¥{{ fenToYuanNum(group.items.reduce((s, i) => s + i.dishPrice * i.quantity, 0)) }}</span>
          </div>
        </template>
        <div v-for="item in group.items" :key="item.id" class="cart-item">
          <el-image :src="item.dishImage || ''" class="item-image" fit="cover">
            <template #error><div class="item-img-default">菜</div></template>
          </el-image>
          <div class="item-info">
            <div class="item-name">{{ item.dishName }}</div>
            <div class="item-price">¥{{ fenToYuanNum(item.dishPrice) }}</div>
          </div>
          <div class="item-ops">
            <el-button size="small" circle :disabled="item.quantity <= 1" @click="changeQty(item, -1)">-</el-button>
            <span class="qty">{{ item.quantity }}</span>
            <el-button size="small" circle @click="changeQty(item, 1)">+</el-button>
            <el-button size="small" text type="danger" @click="removeItem(item)">删除</el-button>
          </div>
        </div>
      </el-card>
    </div>

    <div v-if="cart.length" class="bottom-bar">
      <div class="total">
        合计：<span class="amt">¥{{ fenToYuanNum(totalAmount) }}</span>
      </div>
      <el-button text @click="clearAll">清空</el-button>
      <el-button type="primary" @click="goCheckout">去结算</el-button>
    </div>
  </div>
</template>

<style scoped>
.cart-page { max-width: 720px; margin: 0 auto; padding: 12px 12px 160px; }
.page-title { font-weight: 600; }
.cart-group { margin-top: 12px; }
.group-header { display: flex; justify-content: space-between; align-items: center; }
.shop-name { font-weight: 600; }
.group-total { color: #ff7315; }
.cart-item { display: flex; align-items: center; gap: 12px; padding: 8px 0; }
.item-image { width: 56px; height: 56px; border-radius: 8px; flex-shrink: 0; }
.item-img-default { display: flex; align-items: center; justify-content: center; width: 100%; height: 100%; background: #ffe8d1; color: #ff7315; }
.item-info { flex: 1; min-width: 0; }
.item-name { font-size: 14px; }
.item-price { color: #ff7315; margin-top: 4px; font-weight: 500; }
.item-ops { display: flex; align-items: center; gap: 8px; }
.qty { min-width: 24px; text-align: center; }
.bottom-bar {
  position: fixed; bottom: 68px; left: 50%; transform: translateX(-50%);
  z-index: 99; width: 100%; max-width: 720px;
  display: flex; justify-content: flex-end; align-items: center; gap: 12px;
  padding: 12px 16px; background: #fff; border-top: 1px solid #ebedf0;
}
.total { margin-right: auto; font-size: 14px; }
.amt { color: #ff7315; font-size: 18px; font-weight: 600; }
</style>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore, marketApi, reviewApi, couponApi, fenToYuanNum, SHOP_CATEGORY_MAP } from '@xywm/shared'

/**
 * 商家详情（FR-05-04/05，接口清单 35/36/55，B-05 优惠券展示）
 * 展示商家信息、满减优惠券、菜单分类+菜品、评价列表；加入购物车
 */
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const shopId = Number(route.params.id)

const shop = ref(null)
const menu = ref([])
const reviews = ref([])
const coupons = ref([])
const loading = ref(false)

const activeCategory = ref('')
const cartItems = ref({}) // dishId -> count

const categories = computed(() => menu.value)
const currentDishes = computed(() => {
  const cat = categories.value.find((c) => c.id === Number(activeCategory.value)) || categories.value[0]
  return cat ? cat.dishes : []
})

const cartTotalCount = computed(() => Object.values(cartItems.value).reduce((s, n) => s + n, 0))

// logo 加载失败时按分类展示对应食物图案（与首页商家卡片一致）
const FOOD_PATTERN_MAP = {
  FAST_FOOD: { emoji: '🍔', gradient: 'linear-gradient(135deg, #ffd08a, #ff7315)' },
  DRINK: { emoji: '🧋', gradient: 'linear-gradient(135deg, #ffb3c8, #f25b9a)' },
  MEAL: { emoji: '🍜', gradient: 'linear-gradient(135deg, #ffc98a, #e8781f)' },
  FRUIT: { emoji: '🍎', gradient: 'linear-gradient(135deg, #b8e986, #3bab5f)' },
  OTHER: { emoji: '🏪', gradient: 'linear-gradient(135deg, #c3d4f5, #5b7fd4)' }
}
const DEFAULT_PATTERN = { emoji: '🍽️', gradient: 'linear-gradient(135deg, #d6d6d6, #a8a8a8)' }
const foodPattern = (shopInfo) => FOOD_PATTERN_MAP[shopInfo?.category] || DEFAULT_PATTERN

// logo 加载失败时移除图片元素，露出下方恒显的分类徽章（与首页卡面同款渐变光晕）
const onLogoError = (e) => { e.target.style.display = 'none' }

const addToCart = async (dish) => {
  if (!userStore.isLoggedIn) {
    return router.push({ path: '/login', query: { redirect: route.fullPath } })
  }
  try {
    await marketApi.addCartItem({ dishId: dish.id, quantity: 1 })
    cartItems.value[dish.id] = (cartItems.value[dish.id] || 0) + 1
    ElMessage.success('已加入购物车')
  } catch (e) { /* 拦截器已提示 */ }
}

const fetchDetail = async () => {
  loading.value = true
  try {
    shop.value = await marketApi.getShopDetail(shopId)
    // 菜单（接口返回 {shopId, shopName, categories:[...]}）
    const menuRes = await marketApi.getShopMenu(shopId)
    const list = (menuRes && menuRes.categories) || []
    menu.value = list
      .map((c) => ({ ...c, dishes: (c.dishes || []).filter((d) => d.stockStatus === 1) }))
      .filter((c) => c.dishes.length > 0)
    if (menu.value.length) activeCategory.value = String(menu.value[0].id)
    // 评价（分页 records）
    const reviewRes = await reviewApi.getShopReviews(shopId)
    reviews.value = (reviewRes && reviewRes.records) || []
    // 优惠券（B-05）：仅生效中且在活动期内
    coupons.value = await couponApi.getShopCoupons(shopId)
  } catch (e) {
    ElMessage.error('商家不存在或已下架')
  } finally {
    loading.value = false
  }
}

onMounted(fetchDetail)
</script>

<template>
  <div v-loading="loading" class="shop-detail-page">
    <div class="shop-head">
      <el-page-header @back="router.back()">
        <template #content>
          <span class="shop-title">{{ shop?.name }}</span>
        </template>
      </el-page-header>
      <div class="shop-banner" v-if="shop">
        <div class="banner-logo">
          <div class="banner-logo-default" :style="{ background: foodPattern(shop).gradient }">
            <span class="logo-emoji">{{ foodPattern(shop).emoji }}</span>
          </div>
          <img v-if="shop.logo" :src="shop.logo" class="banner-logo-img" alt="" loading="lazy" @error="onLogoError" />
        </div>
        <div class="banner-info">
          <div class="name">{{ shop.name }}</div>
          <div class="tags">
            <el-tag size="small" type="warning" effect="plain">{{ SHOP_CATEGORY_MAP[shop.category]?.label }}</el-tag>
            <el-tag size="small" type="success" effect="plain" v-if="shop.businessStatus === 1">营业中</el-tag>
            <el-tag size="small" type="info" effect="plain" v-else>已休息</el-tag>
          </div>
          <div class="meta">
            <span>评分 {{ shop.overallRating ?? '-' }}</span>
            <span>月售 {{ shop.monthSales || 0 }}</span>
            <span>起送 ¥{{ fenToYuanNum(shop.minPrice) }}</span>
            <span>配送费 ¥{{ fenToYuanNum(shop.deliveryFee) }}</span>
            <span>约 {{ shop.estimatedDeliveryMin }} 分钟</span>
          </div>
          <div v-if="shop.notices" class="notice">公告：{{ shop.notices }}</div>
        </div>
      </div>
    </div>

    <!-- 满减优惠券（B-05） -->
    <div v-if="shop && coupons.length" class="coupon-section">
      <div v-for="c in coupons" :key="c.id" class="coupon-card">
        <div class="coupon-left">
          <span class="coupon-discount">¥{{ fenToYuanNum(c.discount) }}</span>
          <span class="coupon-threshold">{{ c.threshold > 0 ? `满 ¥${fenToYuanNum(c.threshold)} 可用` : '无门槛' }}</span>
        </div>
        <div class="coupon-right">
          <div class="coupon-name-row">
            <div class="coupon-name">{{ c.name }}</div>
            <el-tag v-if="c.memberOnly === 1" size="small" type="warning" effect="dark">会员专享</el-tag>
          </div>
          <div class="coupon-tip">下单时可享受满减</div>
        </div>
      </div>
    </div>

    <div v-if="shop" class="shop-content">
      <!-- 菜单分类侧栏 -->
      <div class="category-bar">
        <div
          v-for="cat in categories"
          :key="cat.id"
          class="category-item"
          :class="{ active: Number(activeCategory) === Number(cat.id) }"
          @click="activeCategory = String(cat.id)"
        >
          {{ cat.name }}
        </div>
      </div>
      <!-- 菜品列表 -->
      <div class="dish-list">
        <el-card v-for="dish in currentDishes" :key="dish.id" class="dish-card" shadow="hover">
          <div class="dish-main">
            <el-image :src="dish.image || ''" class="dish-image" fit="cover">
              <template #error><div class="dish-image-default">菜</div></template>
            </el-image>
            <div class="dish-info">
              <div class="dish-name">{{ dish.name }}</div>
              <div v-if="dish.tag" class="dish-flavor">
                <el-tag size="small" effect="plain">{{ dish.tag }}</el-tag>
              </div>
              <div class="dish-bottom">
                <span class="dish-price">¥{{ fenToYuanNum(dish.price) }}</span>
                <span class="dish-sales">月售 {{ dish.monthSales || 0 }}</span>
                <el-button type="primary" size="small" :disabled="shop?.businessStatus !== 1" @click="addToCart(dish)">＋ 加入购物车</el-button>
              </div>
            </div>
          </div>
        </el-card>
      </div>
    </div>

    <!-- 评价 -->
    <el-card v-if="reviews.length" class="review-section" shadow="never">
      <template #header><span>用户评价 ({{ reviews.length }})</span></template>
      <div v-for="r in reviews" :key="r.id" class="review-item">
        <div class="review-top">
          <span class="review-user">{{ r.userNickname }}</span>
          <el-rate :model-value="r.rating" disabled size="small" />
        </div>
        <div class="review-content">{{ r.content }}</div>
        <div class="review-time">{{ r.createTime }}</div>
      </div>
    </el-card>

    <!-- 底部操作栏：送往购物车 -->
    <div class="bottom-bar">
      <div class="cart-total" @click="router.push('/cart')">
        <el-badge :value="cartTotalCount" :hidden="cartTotalCount === 0">
          <el-icon :size="24"><ShoppingCart /></el-icon>
        </el-badge>
        <span>购物车 ({{ cartTotalCount }})</span>
      </div>
      <el-button type="primary" :disabled="cartTotalCount === 0" @click="router.push('/cart')">去结算</el-button>
    </div>
  </div>
</template>

<style scoped>
.shop-detail-page { max-width: 720px; margin: 0 auto; padding: 12px 12px 160px; }
.shop-head { margin-bottom: 12px; }
.shop-title { font-weight: 600; }
.shop-banner { display: flex; gap: 12px; margin-top: 12px; padding: 12px; background: #fff; border-radius: 10px; }
.banner-logo { position: relative; width: 80px; height: 80px; border-radius: 8px; overflow: hidden; flex-shrink: 0; }
.banner-logo-img { position: absolute; inset: 12px; width: auto; height: auto; border-radius: 50%; object-fit: cover; box-shadow: 0 0 0 2px rgba(255, 255, 255, 0.9), 0 2px 6px rgba(0, 0, 0, 0.18); }
.banner-logo-default {
  position: relative;
  display: flex; align-items: center; justify-content: center;
  width: 100%; height: 100%;
  border-radius: 8px; overflow: hidden;
}
.banner-logo-default::before {
  content: '';
  position: absolute;
  right: -14%; top: -14%;
  width: 72%; height: 72%;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.55) 0%, rgba(255, 255, 255, 0) 68%);
  pointer-events: none;
}
.banner-logo-default::after {
  content: '';
  position: absolute;
  left: -22%; bottom: -22%;
  width: 62%; height: 62%;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.2) 0%, rgba(255, 255, 255, 0) 64%);
  pointer-events: none;
}
.logo-emoji { position: relative; font-size: 32px; line-height: 1; filter: drop-shadow(0 2px 6px rgba(0, 0, 0, 0.25)); }
.banner-info { flex: 1; min-width: 0; }
.name { font-size: 18px; font-weight: 600; margin-bottom: 4px; }
.tags { display: flex; gap: 6px; margin-bottom: 6px; }
.meta { display: flex; flex-wrap: wrap; gap: 10px; color: #666; font-size: 13px; }
.notice { color: #ff7315; font-size: 12px; margin-top: 6px; }
.coupon-section { display: flex; gap: 8px; margin: 0 0 12px; overflow-x: auto; padding-bottom: 2px; }
.coupon-card {
  flex-shrink: 0; display: flex; align-items: stretch;
  background: linear-gradient(135deg, #fff4e6, #ffe1c2);
  border: 1px solid #ffd9a8; border-radius: 10px; overflow: hidden;
}
.coupon-left {
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  padding: 10px 12px; background: #ff7315; color: #fff; min-width: 86px;
}
.coupon-discount { font-size: 20px; font-weight: 700; line-height: 1.2; }
.coupon-threshold { font-size: 11px; opacity: 0.9; margin-top: 2px; }
.coupon-right { padding: 10px 12px; display: flex; flex-direction: column; justify-content: center; }
.coupon-name-row { display: flex; align-items: center; gap: 6px; }
.coupon-name { font-size: 14px; font-weight: 600; color: #5a3a1a; }
.coupon-tip { font-size: 12px; color: #b07a3a; margin-top: 2px; }
.shop-content { display: flex; gap: 12px; }
.category-bar { width: 90px; flex-shrink: 0; }
.category-item { padding: 10px 6px; background: #fff; border-radius: 6px; margin-bottom: 6px; text-align: center; font-size: 13px; cursor: pointer; }
.category-item.active { background: #ff7315; color: #fff; }
.dish-list { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 8px; }
.dish-card { width: 100%; }
.dish-main { display: flex; gap: 12px; }
.dish-image { width: 70px; height: 70px; border-radius: 8px; flex-shrink: 0; }
.dish-image-default { display: flex; align-items: center; justify-content: center; width: 100%; height: 100%; background: #ffe8d1; color: #ff7315; }
.dish-info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }
.dish-name { font-size: 15px; font-weight: 500; }
.dish-desc { color: #999; font-size: 12px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.dish-flavor { display: flex; gap: 4px; flex-wrap: wrap; }
.dish-bottom { display: flex; align-items: center; justify-content: space-between; margin-top: auto; }
.dish-price { color: #ff7315; font-weight: 600; }
.review-section { margin-top: 12px; }
.review-item { padding: 10px 0; border-bottom: 1px solid #f0f0f0; }
.review-top { display: flex; align-items: center; gap: 12px; margin-bottom: 4px; }
.review-user { font-size: 14px; font-weight: 500; }
.review-content { color: #333; font-size: 14px; }
.review-time { color: #bbb; font-size: 12px; margin-top: 4px; }
.bottom-bar {
  position: fixed; bottom: 68px; left: 50%; transform: translateX(-50%);
  z-index: 99; width: 100%; max-width: 720px;
  display: flex; align-items: center; justify-content: space-between;
  padding: 10px 16px; background: #fff; border-top: 1px solid #ebedf0;
}
.cart-total { display: flex; align-items: center; gap: 8px; cursor: pointer; }
</style>
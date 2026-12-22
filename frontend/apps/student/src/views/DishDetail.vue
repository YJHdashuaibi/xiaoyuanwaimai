<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore, marketApi, fenToYuanNum } from '@xywm/shared'

/**
 * 菜品详情（FR-05-04，接口清单 37 搜索/详情）
 */
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const dishId = Number(route.params.id)

const dish = ref(null)
const shopName = ref('')
const result = ref(null)

onMounted(async () => {
  try {
    // 通过菜品搜索接口命中（searchDish 返回分页 records）
    const res = await marketApi.searchDish({ keyword: dishId, page: 1, size: 10 })
    const list = (res && res.records) || []
    const hit = list.find((d) => Number(d.id) === dishId)
    if (hit) {
      dish.value = hit
    } else {
      ElMessage.warning('未找到该菜品')
      router.replace('/')
    }
  } catch (e) {
    ElMessage.error('菜品不存在')
    router.replace('/')
  }
})

const addToCart = async (d) => {
  if (!userStore.isLoggedIn) {
    return router.push({ path: '/login', query: { redirect: route.fullPath } })
  }
  try {
    await marketApi.addCartItem({ dishId: d.id, quantity: 1 })
    ElMessage.success('已加入购物车')
  } catch (e) { /* 拦截器已提示 */ }
}
</script>

<template>
  <div class="dish-detail-page">
    <el-page-header @back="$router.back()">
      <template #content><span class="page-title">菜品详情</span></template>
    </el-page-header>
    <div v-if="dish" class="dish-card">
      <el-image :src="dish.image || ''" class="dish-hero" fit="cover">
        <template #error><div class="hero-default">菜</div></template>
      </el-image>
      <div class="dish-body">
        <div class="name">{{ dish.name }}</div>
        <div class="price">¥{{ fenToYuanNum(dish.price) }}</div>
        <div v-if="dish.tag" class="flavors">
          <el-tag size="small">{{ dish.tag }}</el-tag>
        </div>
        <div class="shop-link" @click="router.push(`/shop/${dish.shopId}`)">查看商家（{{ dish.shopName }}）→</div>
      </div>
      <div class="bottom-bar">
        <span class="tip">月售 {{ dish.monthSales || 0 }}</span>
        <el-button type="primary" @click="addToCart(dish)">加入购物车</el-button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.dish-detail-page { max-width: 720px; margin: 0 auto; padding: 12px 12px 160px; }
.page-title { font-weight: 600; }
.dish-card { background: #fff; border-radius: 10px; margin-top: 12px; overflow: hidden; padding-bottom: 56px; }
.dish-hero { width: 100%; height: 260px; }
.hero-default { display: flex; align-items: center; justify-content: center; width: 100%; height: 100%; background: linear-gradient(135deg, #ffe8d1, #ffd9b3); color: var(--brand); font-size: 40px; border-radius: var(--radius-lg); }
.dish-body { padding: 16px; }
.name { font-size: 18px; font-weight: 600; margin-bottom: 6px; }
.price { color: #ff7315; font-size: 22px; font-weight: 600; margin: 8px 0; }
.desc { color: #666; margin: 4px 0; font-size: 14px; }
.flavors { display: flex; gap: 6px; margin: 8px 0; }
.shop-link { color: #409eff; margin-top: 12px; cursor: pointer; }
.bottom-bar {
  position: fixed; bottom: 68px; left: 50%; transform: translateX(-50%);
  z-index: 99; width: 100%; max-width: 720px;
  display: flex; justify-content: space-between; align-items: center;
  padding: 12px 16px; background: #fff; border-top: 1px solid #ebedf0;
}
.tip { color: #999; font-size: 13px; }
</style>
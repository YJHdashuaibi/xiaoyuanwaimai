<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { marketApi } from '@xywm/shared'
import { SHOP_CATEGORY_MAP } from '@xywm/shared'
import { SHOP_ZONE_MAP } from '@xywm/shared'
import { fenToYuanNum } from '@xywm/shared'
import { PORTAL_ORIGIN, DEFAULT_AVATAR } from '@xywm/shared'
import { useUserStore } from '@xywm/shared'
import { ElMessage } from 'element-plus'

/**
 * 首页：商家列表（FR-05-01~03）
 * 支持关键词搜索（商家名/菜品名）、分类筛选、评分/销量排序（接口清单 34）
 * 配送区域（定位）：可切换大学城美食街/南门商业广场/北门小吃街等商圈，仅展示当前区域可配送店铺
 */
const shops = ref([])
const loading = ref(false)

// 当前配送区域（定位）：'' 表示全部门店，切换后按 SHOP_ZONE_MAP 过滤（接口清单 34 zone 参数）
const zoneOptions = [{ value: '', label: '全部门店' }].concat(
  Object.entries(SHOP_ZONE_MAP).map(([value, item]) => ({ value, label: item.label }))
)
const currentZoneLabel = computed(
  () => (SHOP_ZONE_MAP[query.zone] || { label: '全部门店' }).label
)
// 定位标签提示：所在商圈下仅展示该区域可配送商家
const currentZoneTip = computed(
  () => (query.zone === '' ? '当前定位：全部门店，可选择配送区域' : `当前定位：${currentZoneLabel.value}，仅显示该区域可配送商家`)
)

const query = reactive({
  keyword: '',
  category: '',
  zone: '',
  sort: 'default' // default / rating / sales
})
const categoryOptions = Object.entries(SHOP_CATEGORY_MAP).map(([value, item]) => ({ value, label: item.label }))
const sortOptions = [
  { value: 'default', label: '默认' },
  { value: 'rating', label: '评分优先' },
  { value: 'sales', label: '销量优先' }
]

// 卡面顶部主题（FR-05-01）：整屏列表内「颜色与右上角商品互不重复」
// UNIQUE_GRADIENTS 为色相分明的全局渐变色序列，按列表顺序逐一分配，保证同屏多家店顶部颜色无重复
const UNIQUE_GRADIENTS = [
  'linear-gradient(135deg, #ff9a56, #e8461b)', // 橙
  'linear-gradient(135deg, #f9a8d4, #d62f8f)', // 粉
  'linear-gradient(135deg, #7ee081, #189e4b)', // 绿
  'linear-gradient(135deg, #6db5f0, #2563eb)', // 蓝
  'linear-gradient(135deg, #b7a6f6, #7c3aed)', // 紫
  'linear-gradient(135deg, #ff7a7a, #d61f1f)', // 红
  'linear-gradient(135deg, #ffd23f, #eab308)', // 黄
  'linear-gradient(135deg, #5eead4, #0d9488)', // 青
  'linear-gradient(135deg, #fda4af, #e11d48)', // 玫红
  'linear-gradient(135deg, #a7f3d0, #059669)'  // 翠绿
]
// 右上角商品图案：经验分类的商品意向，同类内逐个取用避免店内重复
const CATEGORY_EMOJIS = {
  FAST_FOOD: ['🍔', '🍟', '🌭', '🍗'],
  DRINK: ['🧋', '🍹', '🍵', '🧃'],
  MEAL: ['🍜', '🥘', '🍛', '🍚'],
  FRUIT: ['🍎', '🥭', '🍉', '🍌'],
  OTHER: ['🏪', '🛒', '🍱', '🥡']
}
const FALLBACK_EMOJIS = ['🍽️', '🥡', '🍱', '🏪']
const DEFAULT_PATTERN = { emoji: '🍽️', gradient: 'linear-gradient(135deg, #d6d6d6, #a8a8a8)' }
// shopId -> 已分配主题（fetchList 后构建）
const themePool = new Map()

/** 列表内分配：全局渐变色按顺序绝不重复；右上角商品按分类轮换 */
const buildThemePool = (list) => {
  themePool.clear()
  const emojiCounters = new Map() // category -> 已取商品数
  list.forEach((shop, i) => {
    const emojis = CATEGORY_EMOJIS[shop.category] || FALLBACK_EMOJIS
    const counter = emojiCounters.get(shop.category) || 0
    emojiCounters.set(shop.category, counter + 1)
    themePool.set(Number(shop.id), {
      emoji: emojis[counter % emojis.length],
      gradient: UNIQUE_GRADIENTS[i % UNIQUE_GRADIENTS.length]
    })
  })
}

const foodPattern = (shop) => themePool.get(Number(shop.id)) || DEFAULT_PATTERN

// 招牌菜展示图案：按店铺品类为招牌菜指定食物 emoji（FR-05-01 卡面售卖内容可视化）
const DISH_EMOJI_MAP = {
  FAST_FOOD: ['🍔', '🍟', '🌭'],
  DRINK: ['🧋', '🍹', '🍵'],
  MEAL: ['🍛', '🍜', '🥘'],
  FRUIT: ['🍎', '🥭', '🍊'],
  OTHER: ['🥡', '🍱', '🍽️']
}
const DEFAULT_DISH_EMOJIS = ['🥡', '🍱', '🍽️']
const dishEmoji = (shop, index) => (DISH_EMOJI_MAP[shop.category] || DEFAULT_DISH_EMOJIS)[Math.min(index, 2)]

// 评分文案与区间配色（FR-05-01 卡面评分可读性）
const RATING_MAP = [
  { min: 4.5, label: '口碑极佳', color: '#f25b5b' },
  { min: 4.0, label: '好评如潮', color: '#f25b5b' },
  { min: 3.5, label: '口碑不错', color: '#ff9055' },
  { min: 0, label: '新店尝鲜', color: '#a8a8a8' }
]
const shellRatingInfo = (shop) => {
  const rating = Number(shop.overallRating) || 0
  return RATING_MAP.find((r) => rating >= r.min) || RATING_MAP[RATING_MAP.length - 1]
}

// 营业时间文案：跨午夜（close < open）按环形时段展示，open 为空视为全天营业
const businessHoursText = (shop) => {
  if (!shop.openTime) return '全天营业'
  const range = `${shop.openTime.slice(0, 5)}-${shop.closeTime ? shop.closeTime.slice(0, 5) : ''}`
  return shop.closeTime && shop.closeTime < shop.openTime ? `${range}（次日）` : range
}

// 配送费文案：0 视为免配送费
const deliveryFeeText = (shop) =>
  Number(shop.deliveryFee) === 0 ? '免配送费' : `配送费 ¥${fenToYuanNum(shop.deliveryFee)}`

// logo 加载失败时移除图片元素，露出下方恒显的分类徽章（与卡面横幅同款渐变光晕）
const onLogoError = (e) => { e.target.style.display = 'none' }

const fetchList = async () => {
  loading.value = true
  try {
    const res = await marketApi.getShopList({
      zone: query.zone || undefined,
      keyword: query.keyword || undefined,
      category: query.category || undefined,
      sort: query.sort,
      page: 1,
      size: 50
    })
    shops.value = (res && res.records) || []
    buildThemePool(shops.value)
  } catch (e) {
    shops.value = []
  } finally {
    loading.value = false
  }
}

const handleSearch = () => fetchList()

const router = useRouter()
const userStore = useUserStore()

// 返回总端门户便捷切换身份（script 上下文内才能直接访问 window）
const goPortal = () => { window.location.href = PORTAL_ORIGIN }

// 头像入口：进入「我的」页，未登录时由全局路由守卫带 redirect 引导登录
const goMine = () => { router.push('/mine') }

// 切换配送区域（定位）：重置筛选条件、按所选商圈刷新商家并滚动到列表（多区域点餐）
const handleZoneChange = async (zone) => {
  query.zone = zone || ''
  query.keyword = ''
  query.category = ''
  query.sort = 'default'
  await fetchList()
  document.querySelector('.home-page .shop-list')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

onMounted(fetchList)
</script>

<template>
  <div class="home-page">
    <div class="header">
      <div class="header-tools">
        <el-tooltip :content="currentZoneTip" placement="bottom" :visible-arrow="false" effect="light">
          <el-dropdown trigger="click" @command="handleZoneChange">
            <el-tag class="location-tag" effect="light">
              <el-icon><Location /></el-icon>
              <span class="location-text">{{ currentZoneLabel }}</span>
              <el-icon class="location-arrow"><ArrowDown /></el-icon>
            </el-tag>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item
                  v-for="z in zoneOptions"
                  :key="z.value"
                  :command="z.value"
                  :class="{ 'zone-active': z.value === query.zone }"
                >{{ z.label }}</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </el-tooltip>
        <div class="header-actions">
          <el-tooltip :content="userStore.isLoggedIn ? '我的' : '去登录'" placement="bottom" :visible-arrow="false" effect="light">
            <div class="user-avatar" @click="goMine">
              <el-avatar :size="32" :src="userStore.userInfo?.avatar || DEFAULT_AVATAR">
                {{ (userStore.userInfo?.nickname || '我').slice(0, 1) }}
              </el-avatar>
            </div>
          </el-tooltip>
          <el-button class="portal-btn" size="small" plain round @click="goPortal">
            <el-icon><Switch /></el-icon>切换身份
          </el-button>
        </div>
      </div>
      <div class="search-bar">
        <el-input v-model="query.keyword" placeholder="搜索商家 / 菜品" clearable @keyup.enter="handleSearch">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
      </div>
    </div>

    <div class="filter-bar">
      <el-select v-model="query.category" placeholder="全部分类" clearable size="small" style="width: 120px" @change="fetchList">
        <el-option v-for="c in categoryOptions" :key="c.value" :label="c.label" :value="c.value" />
      </el-select>
      <el-radio-group v-model="query.sort" size="small" @change="fetchList">
        <el-radio-button v-for="s in sortOptions" :key="s.value" :value="s.value">{{ s.label }}</el-radio-button>
      </el-radio-group>
    </div>

    <div v-loading="loading" class="shop-list">
      <el-empty v-if="!loading && shops.length === 0" description="暂无营业中的商家" />
      <el-card
        v-for="shop in shops"
        :key="shop.id"
        class="shop-card"
        shadow="hover"
        @click="$router.push(`/shop/${shop.id}`)"
      >
        <div class="shop-banner" :style="{ background: foodPattern(shop).gradient }">
          <div class="banner-emoji" :style="{ background: foodPattern(shop).gradient }">{{ foodPattern(shop).emoji }}</div>
          <div class="banner-mask"></div>
          <div class="banner-title">
            <span class="banner-name">{{ shop.name }}</span>
            <el-tag class="banner-cat" size="small" effect="dark">{{ SHOP_CATEGORY_MAP[shop.category]?.label }}</el-tag>
          </div>
        </div>
        <div class="shop-main">
          <div class="shop-top">
            <div class="shop-logo">
              <div class="logo-default" :style="{ background: foodPattern(shop).gradient }">
                <span class="logo-emoji">{{ foodPattern(shop).emoji }}</span>
              </div>
              <img v-if="shop.logo" :src="shop.logo" class="shop-logo-img" alt="" loading="lazy" @error="onLogoError" />
            </div>
            <div class="shop-info">
              <div class="shop-tags">
                <el-rate :model-value="shop.overallRating" disabled allow-half :max="5" size="small" />
                <span class="rating-num" :style="{ color: shellRatingInfo(shop).color }">{{ Number(shop.overallRating).toFixed(1) }}</span>
                <span class="rating-label" :style="{ color: shellRatingInfo(shop).color }">{{ shellRatingInfo(shop).label }}</span>
                <span class="sales">月售 {{ shop.monthSales || 0 }}</span>
              </div>
              <div class="shop-meta">
                <span>起送 ¥{{ fenToYuanNum(shop.minPrice) }}</span>
                <span :class="{ 'fee-free': Number(shop.deliveryFee) === 0 }">{{ deliveryFeeText(shop) }}</span>
                <span>约 {{ shop.estimatedDeliveryMin }} 分钟</span>
                <span class="hours">营业 {{ businessHoursText(shop) }}</span>
              </div>
            </div>
          </div>
          <div v-if="shop.featuredDishes && shop.featuredDishes.length" class="shop-featured">
            <div class="featured-label">&#127860; 本店招牌</div>
            <div class="featured-list">
              <div v-for="(d, i) in shop.featuredDishes.slice(0, 3)" :key="d.id" class="featured-item">
                <span class="featured-emoji">{{ dishEmoji(shop, i) }}</span>
                <span class="featured-name">{{ d.name }}</span>
                <span class="featured-price">¥{{ fenToYuanNum(d.price) }}</span>
              </div>
            </div>
          </div>
          <div v-if="shop.notices" class="shop-notice">
            <span class="notice-dot">&#128227;</span>
            <span class="notice-text">{{ shop.notices }}</span>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<style scoped>
.home-page { padding: 12px; max-width: 720px; margin: 0 auto; }
.header { display: flex; flex-direction: column; gap: 10px; }
.header-tools { display: flex; align-items: center; gap: 10px; }
.header-actions { margin-left: auto; display: flex; align-items: center; gap: 10px; }
.user-avatar {
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  transition: transform 0.2s;
}
.user-avatar:hover { transform: translateY(-1px); }
.user-avatar:active { transform: scale(0.95); }
.user-avatar .el-avatar {
  background: linear-gradient(135deg, #ff9a56, #e8461b);
  font-weight: 600;
  color: #fff;
  border: 2px solid rgba(255, 255, 255, 0.9);
  box-shadow: 0 2px 8px rgba(255, 115, 21, 0.3);
}
.search-bar { display: flex; gap: 8px; min-width: 0; }
.search-bar .el-input { flex: 1; }
.location-tag {
  flex-shrink: 0;
  cursor: pointer;
  display: inline-flex; align-items: center; gap: 4px;
  transition: transform 0.2s, box-shadow 0.2s;
  background: linear-gradient(135deg, #fff3e4, #ffe3c2);
  border: none;
}
.location-tag:hover { transform: translateY(-1px); box-shadow: 0 2px 8px rgba(255, 115, 21, 0.25); }
.location-tag:active { transform: scale(0.95); }
.location-text { line-height: 1; font-weight: 500; color: var(--brand); }
.location-arrow { font-size: 12px; color: var(--brand); transition: transform 0.2s; }
:deep(.el-dropdown:hover .location-arrow) { transform: translateY(1px); }
.zone-active { color: var(--brand); font-weight: 600; }
.portal-btn { flex-shrink: 0; }
.filter-bar { display: flex; align-items: center; gap: 12px; margin: 12px 0; }
.shop-list { display: flex; flex-direction: column; gap: 10px; }
.shop-card {
  cursor: pointer;
  overflow: hidden;
  border: none;
  border-radius: 14px;
  transform: translateY(0);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}
.shop-card:hover { transform: translateY(-3px); box-shadow: 0 6px 20px rgba(0, 0, 0, 0.12) !important; }
.shop-card:active { transform: translateY(-1px); }
.shop-card :deep(.el-card__body) { padding: 0; }

/* 顶部横幅：品类主题封面（售卖内容第一视觉，FR-05-01） */
.shop-banner {
  position: relative;
  height: 104px;
  overflow: hidden;
}
.banner-emoji {
  position: absolute;
  right: -14px;
  top: -14px;
  width: 92px;
  height: 92px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 48px;
  opacity: 0.9;
  -webkit-mask-image: radial-gradient(circle, #000 60%, transparent 61%);
  mask-image: radial-gradient(circle, #000 60%, transparent 61%);
  filter: drop-shadow(0 2px 6px rgba(0, 0, 0, 0.18));
}
.banner-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, rgba(0, 0, 0, 0.18), rgba(0, 0, 0, 0.42));
}
.banner-title {
  position: absolute;
  left: 16px;
  bottom: 14px;
  display: flex;
  align-items: center;
  gap: 8px;
  z-index: 2;
  max-width: calc(100% - 32px);
}
.banner-name {
  font-size: 18px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 0.5px;
  text-shadow: 0 1px 4px rgba(0, 0, 0, 0.3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 70%;
}
.banner-cat {
  flex-shrink: 0;
  border: 1px solid rgba(255, 255, 255, 0.55);
  background: rgba(255, 255, 255, 0.22);
  color: #fff;
  backdrop-filter: blur(2px);
  font-size: 12px;
}

/* 主体信息 */
.shop-main { padding: 12px 14px 12px; }
.shop-top { display: flex; gap: 12px; }
.shop-logo {
  position: relative;
  width: 64px;
  height: 64px;
  border-radius: 12px;
  flex-shrink: 0;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}
.shop-logo-img {
  position: absolute;
  inset: 9px;
  width: auto;
  height: auto;
  border-radius: 50%;
  object-fit: cover;
  box-shadow: 0 0 0 2px rgba(255, 255, 255, 0.9), 0 2px 6px rgba(0, 0, 0, 0.18);
}
/* 商家占位 Logo：与卡面横幅同款渐变光晕（FR-05-01） */
.logo-default {
  position: relative;
  display: flex; align-items: center; justify-content: center;
  width: 100%; height: 100%;
  color: #fff; border-radius: 12px; overflow: hidden;
}
.logo-default::before {
  content: '';
  position: absolute;
  right: -14%; top: -14%;
  width: 72%; height: 72%;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.55) 0%, rgba(255, 255, 255, 0) 68%);
  pointer-events: none;
}
.logo-default::after {
  content: '';
  position: absolute;
  left: -22%; bottom: -22%;
  width: 62%; height: 62%;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.2) 0%, rgba(255, 255, 255, 0) 64%);
  pointer-events: none;
}
.logo-emoji {
  position: relative;
  font-size: 32px;
  line-height: 1;
  filter: drop-shadow(0 2px 6px rgba(0, 0, 0, 0.25));
}
.shop-info { flex: 1; min-width: 0; display: flex; flex-direction: column; justify-content: center; }
.shop-tags { display: flex; align-items: center; gap: 8px; margin: 4px 0; }
.rating-num { font-size: 14px; font-weight: 700; line-height: 1; }
.rating-label { font-size: 12px; line-height: 1; flex-shrink: 0; }
.sales { color: #999; font-size: 12px; margin-left: auto; }
.shop-meta { display: flex; flex-wrap: wrap; gap: 6px 14px; color: #666; font-size: 12px; }
.shop-meta .fee-free { color: #ff7315; font-weight: 600; }
.shop-meta .hours { color: #999; }

/* 招牌菜区（售卖内容，FR-05-01） */
.shop-featured { margin-top: 10px; padding-top: 10px; border-top: 1px dashed #eee; }
.featured-label { font-size: 12px; color: #999; margin-bottom: 8px; }
.featured-list { display: flex; gap: 8px; }
.featured-item {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 10px;
  border-radius: 10px;
  background: #f7f8fa;
  border: 1px solid #f0f1f3;
}
.featured-emoji { font-size: 20px; flex-shrink: 0; }
.featured-name {
  font-size: 13px;
  color: #333;
  font-weight: 500;
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.featured-price { font-size: 13px; font-weight: 700; color: #ff7315; flex-shrink: 0; }

.shop-notice {
  display: flex; align-items: center; gap: 4px;
  color: #ff7315; font-size: 12px; margin-top: 10px;
  background: var(--brand-bg); padding: 4px 8px; border-radius: 6px;
  max-width: 100%; overflow: hidden;
}
.notice-dot { flex-shrink: 0; font-size: 11px; }
.notice-text { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
</style>
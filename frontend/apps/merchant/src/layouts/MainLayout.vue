<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore, PORTAL_ORIGIN } from '@xywm/shared'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const menus = [
  { index: '/', title: '工作台', icon: 'Odometer' },
  { index: '/apply', title: '入驻申请', icon: 'DocumentChecked' },
  { index: '/shop', title: '店铺管理', icon: 'Shop' },
  { index: '/menu', title: '菜单管理', icon: 'Dish' },
  { index: '/coupon', title: '优惠券管理', icon: 'Ticket' },
  { index: '/orders', title: '订单管理', icon: 'List' },
  { index: '/profile', title: '账号设置', icon: 'User' }
]

const activeMenu = computed(() => {
  if (route.path.startsWith('/orders/')) return '/orders'
  return route.path
})

const handleLogout = () => {
  userStore.reset()
  // 退出后回到总部门户，便于切换身份进入其他端
  window.location.href = PORTAL_ORIGIN
}

// 返回总端门户便捷切换身份（script 上下文内才能直接访问 window）
const switchToPortal = () => { window.location.href = PORTAL_ORIGIN }

const handleCommand = (c) => {
  if (c === 'logout') handleLogout()
  if (c === 'switch') switchToPortal()
}
</script>

<template>
  <el-container class="layout">
    <el-aside width="210px" class="aside">
      <div class="logo">
        <span class="logo-text">校园外卖</span>
        <span class="logo-sub">商家端</span>
      </div>
      <el-menu :default-active="activeMenu" router class="menu">
        <el-menu-item v-for="m in menus" :key="m.index" :index="m.index">
          <el-icon><component :is="m.icon" /></el-icon>
          <span>{{ m.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-title">{{ route.meta.title }}</div>
        <div class="header-right">
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="28" :src="userStore.userInfo?.avatar">{{ (userStore.userInfo?.nickname || '商家')?.slice(0, 1) }}</el-avatar>
              <span class="nickname">{{ userStore.userInfo?.nickname || '商家' }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="switch">切换身份</el-dropdown-item>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.layout { height: 100vh; }
.aside { background: #1f2d3d; display: flex; flex-direction: column; }
.logo { height: 60px; display: flex; align-items: center; justify-content: center; gap: 6px; color: #fff; background: #1a2634; }
.logo-text { font-size: 18px; font-weight: 700; }
.logo-sub { font-size: 12px; color: #ff9a3c; border: 1px solid #ff9a3c; border-radius: 4px; padding: 1px 4px; }
.menu { border-right: none; background: transparent; --el-menu-bg-color: transparent; --el-menu-text-color: #aab; --el-menu-active-color: #fff; }
.menu :deep(.el-menu-item) { height: 48px; }
.menu :deep(.el-menu-item:hover) { background: #263445; color: #fff; }
.menu :deep(.el-menu-item.is-active) { background: #ff7315; color: #fff; }
.header { background: #fff; display: flex; align-items: center; justify-content: space-between; border-bottom: 1px solid #ebedf0; }
.header-title { font-size: 16px; font-weight: 600; }
.header-right { display: flex; align-items: center; }
.user-info { display: flex; align-items: center; gap: 8px; cursor: pointer; }
.nickname { font-size: 14px; }
.main { background: #f5f7fa; padding: 16px; }
</style>
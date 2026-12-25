<script setup>
import { computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useUserStore, DEFAULT_AVATAR, authApi } from '@xywm/shared'

const route = useRoute()
const userStore = useUserStore()
// 登录/注册页不显示底部导航
const showTabbar = computed(() => !['login', 'register'].includes(route.name))

// 挂载时从后端静默同步最新个人资料，确保刷新后展示数据库真实值（资料持久化兜底）
onMounted(async () => {
  if (!userStore.isLoggedIn) return
  try {
    const info = await authApi.getMyInfo()
    userStore.setUserInfo(info)
  } catch (e) {
    /* token 失效等由请求拦截器统一处理 */
  }
})
</script>

<template>
  <div class="app-container">
    <router-view v-slot="{ Component }">
      <transition name="page" mode="out-in">
        <component :is="Component" :key="route.path" />
      </transition>
    </router-view>
    <div v-if="showTabbar" class="tabbar">
      <RouterLink to="/" class="tabbar-item">
        <el-icon><HomeFilled /></el-icon>
        <span>首页</span>
      </RouterLink>
      <RouterLink to="/orders" class="tabbar-item">
        <el-icon><List /></el-icon>
        <span>订单</span>
      </RouterLink>
      <RouterLink to="/cart" class="tabbar-item">
        <el-icon><ShoppingCart /></el-icon>
        <span>购物车</span>
      </RouterLink>
      <RouterLink to="/mine" class="tabbar-item">
        <span v-if="userStore.isLoggedIn" class="tabbar-avatar">
          <el-avatar :size="26" :src="userStore.userInfo?.avatar || DEFAULT_AVATAR" />
        </span>
        <el-icon v-else><User /></el-icon>
        <span>我的</span>
      </RouterLink>
    </div>
  </div>
</template>

<style>
:root {
  --brand: #ff7315;
  --brand-dark: #e65f00;
  --brand-bg: #fff5ec;
  --radius-lg: 12px;
  --radius-md: 8px;
  --shadow-card: 0 2px 12px rgba(0, 0, 0, 0.05);
  --shadow-float: 0 -4px 18px rgba(0, 0, 0, 0.07);
}
* { margin: 0; padding: 0; box-sizing: border-box; }
body {
  background: linear-gradient(180deg, #fff6ec 0%, #f0f2f5 260px);
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Microsoft YaHei', Arial, sans-serif;
  min-height: 100vh;
}
::-webkit-scrollbar { width: 8px; height: 8px; }
::-webkit-scrollbar-thumb { background: #e2d6c9; border-radius: 4px; }
::-webkit-scrollbar-track { background: transparent; }
.app-container { padding-bottom: 72px; min-height: 100vh; }
/* Element Plus 本地化：卡片、页头统一圆角与阴影 */
.el-card { border-radius: var(--radius-lg); border-color: #f0e9e2; }
.el-page-header { border-radius: var(--radius-lg); }
.tabbar {
  position: fixed; bottom: 0; left: 50%; transform: translateX(-50%);
  z-index: 100; width: 100%; max-width: 720px;
  display: flex; padding: 8px 12px calc(8px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border-top: 1px solid #ebedf0;
  box-shadow: var(--shadow-float);
}
.tabbar-item {
  flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center;
  gap: 3px; font-size: 12px; color: #999; text-decoration: none;
  padding: 4px 0; border-radius: 10px;
  transition: color 0.2s, background 0.2s, transform 0.2s;
}
.tabbar-item .el-icon { font-size: 22px; transition: transform 0.2s; }
.tabbar-avatar { display: inline-flex; }
.tabbar-avatar .el-avatar {
  border: 2px solid #fff;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.18);
  transition: transform 0.2s;
}
.tabbar-item:hover { color: var(--brand); background: rgba(255, 115, 21, 0.06); }
.tabbar-item:active { transform: scale(0.95); }
.tabbar-item.router-link-exact-active {
  color: var(--brand);
  background: rgba(255, 115, 21, 0.08);
}
.tabbar-item.router-link-exact-active .el-icon { transform: translateY(-1px) scale(1.08); }
.tabbar-item.router-link-exact-active .tabbar-avatar .el-avatar {
  box-shadow: 0 2px 8px rgba(255, 115, 21, 0.45);
  transform: translateY(-1px) scale(1.08);
}
/* 页面切换过渡动画 */
.page-enter-active, .page-leave-active { transition: opacity 0.18s ease, transform 0.18s ease; }
.page-enter-from { opacity: 0; transform: translateY(8px); }
.page-leave-to { opacity: 0; transform: translateY(-4px); }
</style>
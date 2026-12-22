<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore, PORTAL_ORIGIN } from '@xywm/shared'

/**
 * 学生端登录页：三端登录已合一，本路由仅作为「统一登录入口」的中转页
 * - 已登录学生身份：直接进入本端首页/原始目标页
 * - 未登录：自动跳转到 8090 统一登录入口（携带原始目标，登录后按角色自动回到对应端）
 * - 保留注册入口，不破坏 FR-01-01 学生注册流程
 */
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const redirect = route.query.redirect ? String(route.query.redirect) : '/'

// 转发到统一登录入口，并携带原始目标页（登录成功后回到对应端具体页面）
const portalUrl = `${PORTAL_ORIGIN}?redirect=${encodeURIComponent(window.location.origin + redirect)}`

const timer = ref(null)

onMounted(() => {
  // 已在本端持有合法学生登录态：无需再走统一入口，直接进入
  if (userStore.isLoggedIn && userStore.role === 'STUDENT') {
    router.replace(redirect)
    return
  }
  timer.value = setTimeout(() => { window.location.replace(portalUrl) }, 1200)
})

function goPortal() {
  clearTimeout(timer.value)
  window.location.replace(portalUrl)
}

function goRegister() {
  clearTimeout(timer.value)
  router.push('/register')
}
</script>

<template>
  <div class="login-redirect">
    <div class="redirect-card">
      <h1 class="brand">校园外卖</h1>
      <p class="subtitle">学生端 · 登录已统一</p>
      <p class="desc">
        学生、商家、管理员均已合并至统一的平台登录入口，<br>
        登录后系统将根据账号角色自动进入对应端。
      </p>
      <el-button type="primary" size="large" class="goto-btn" @click="goPortal">前往统一登录入口</el-button>
      <p class="tip">页面即将自动跳转，若未跳转请点击上方按钮</p>
      <div class="footer-links">
        <span class="link" @click="goRegister">没有账号？去注册</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.login-redirect {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background:
    radial-gradient(50% 45% at 85% 12%, rgba(255, 255, 255, 0.26), transparent 65%),
    radial-gradient(45% 40% at 6% 85%, rgba(168, 224, 99, 0.45), transparent 65%),
    radial-gradient(28% 24% at 22% 8%, rgba(255, 255, 255, 0.32), transparent 60%),
    url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='32' height='32'%3E%3Ccircle cx='3' cy='3' r='1.4' fill='rgba(255,255,255,0.3)'/%3E%3C/svg%3E"),
    linear-gradient(160deg, #4a9424 0%, #56ab2f 45%, #a8e063 100%);
}
.redirect-card {
  width: 400px;
  background: #fff;
  border-radius: 14px;
  padding: 40px 34px 28px;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.18);
  text-align: center;
}
.brand { font-size: 28px; color: #1f2d3d; }
.subtitle { color: #56ab2f; font-weight: 600; margin-top: 4px; }
.desc { color: #666; font-size: 14px; line-height: 1.8; margin: 20px 0 24px; }
.goto-btn { width: 100%; }
.tip { color: #999; font-size: 12px; margin-top: 14px; }
.footer-links { margin-top: 16px; }
.link { color: #2f54eb; font-size: 13px; cursor: pointer; }
</style>
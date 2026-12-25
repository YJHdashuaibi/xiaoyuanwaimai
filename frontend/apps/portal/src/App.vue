<template>
  <div class="portal">
    <div class="portal-header">
      <el-icon class="logo-icon"><School /></el-icon>
      <div class="brand">
        <h1>校园外卖平台</h1>
        <p>一站式校园餐饮服务平台</p>
      </div>
    </div>

    <div class="portal-body">
      <!-- 已登录态：展示当前身份，支持进入对应端 / 退出 -->
      <div v-if="currentAuth" class="identity-banner">
        <div class="identity-info">
          <el-avatar :size="44" :src="currentAuth.userInfo?.avatar || ''" class="identity-avatar">
            {{ (currentAuth.userInfo?.nickname || '用户').slice(0, 1) }}
          </el-avatar>
          <div>
            <div class="identity-title">
              当前身份：{{ currentAuth.userInfo?.nickname || '未命名用户' }}
              <el-tag size="small" type="warning" class="identity-tag">{{ roleName }}</el-tag>
            </div>
            <div class="identity-sub">您已登录{{ roleName }}，可进入对应端，或退出后更换账号登录</div>
          </div>
        </div>
        <div class="identity-actions">
          <el-button type="danger" plain @click="handleLogout">退出该身份</el-button>
          <el-button type="primary" @click="enterCurrentHome">进入{{ roleName }}</el-button>
        </div>
      </div>

      <!-- 三端统一登录入口：学生 / 商家 / 管理员共用（已登录时隐藏，避免与身份卡片重复） -->
      <div v-if="!currentAuth" class="login-card">
        <div class="login-sub">学生、商家、管理员均可凭账号在此登录，系统将自动进入对应端</div>
        <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="handleLogin">
          <el-form-item prop="phone">
            <el-input v-model="form.phone" placeholder="手机号" maxlength="11" clearable>
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="form.password" type="password" placeholder="密码" show-password>
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-button type="primary" size="large" class="login-btn" :loading="loading" @click="handleLogin">
            登 录
          </el-button>
        </el-form>
        <div class="account-tip">
          <div class="tip-title">测试账号（密码均为 123456）</div>
          <div class="tip-rows">
            <div><span class="tip-label">学生端</span>13800001111 / 13800002222</div>
            <div><span class="tip-label">商家端</span>13900001111 / 13900002222 / 13900003333</div>
            <div><span class="tip-label">管理端</span>13800000001</div>
          </div>
        </div>
      </div>

      <div class="footer-note">
        <span class="footer-label">快速进入：</span>
        <a v-for="end in quickEnds" :key="end.url" class="quick-link" href="javascript:void(0)" @click="goEnd(end.url)">
          {{ end.name }}
        </a>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { School, User, Lock } from '@element-plus/icons-vue'
import { authApi, useUserStore, getCookie, deleteCookie, AUTH_COOKIE_KEY } from '@xywm/shared'

/**
 * 三端合一统一登录入口（端口 8090）
 * 任意角色（STUDENT / MERCHANT / ADMIN）手机号+密码登录后，按后端返回 role
 * 自动进入对应端首页；识别跨端 Cookie 中已登录身份并提供「进入当前端 / 退出」。
 */
const userStore = useUserStore()

const formRef = ref()
const loading = ref(false)
const form = ref({ phone: '', password: '' })

const rules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

// 角色 -> 对应端首页（后端 role 固定 STUDENT / MERCHANT / ADMIN）
const ROLE_HOME = {
  STUDENT: 'http://localhost:8081/',
  MERCHANT: 'http://localhost:8082/',
  ADMIN: 'http://localhost:8083/'
}
const roleNameMap = { STUDENT: '学生端', MERCHANT: '商家端', ADMIN: '管理端' }

// 底部快速入口：复用 ROLE_HOME 地址，同标签页跳转，避免多开标签
const quickEnds = [
  { name: '学生端', url: ROLE_HOME.STUDENT },
  { name: '商家端', url: ROLE_HOME.MERCHANT },
  { name: '管理端', url: ROLE_HOME.ADMIN }
]
function goEnd(url) {
  window.location.href = url
}

// 解析目标地址：按角色进入对应端；若携带合法的 redirect（与角色对应端同源）则回到具体页面
function resolveTarget(role) {
  const params = new URLSearchParams(window.location.search)
  const redirect = params.get('redirect')
  if (redirect) {
    try {
      const url = new URL(redirect)
      const homeOrigin = new URL(ROLE_HOME[role] || ROLE_HOME.STUDENT).origin
      if (url.origin === homeOrigin) return url.href
    } catch (e) {
      /* 不合法地址忽略，回退首页 */
    }
  }
  return ROLE_HOME[role] || ROLE_HOME.STUDENT
}

// 读取跨端 Cookie 中的当前登录身份
const currentAuth = ref(null)
function readAuth() {
  const raw = getCookie(AUTH_COOKIE_KEY)
  if (!raw) return
  try {
    const parsed = JSON.parse(raw)
    if (parsed && parsed.token) currentAuth.value = parsed
  } catch (e) {
    currentAuth.value = null
  }
}
readAuth()

const roleName = computed(() => {
  const role = currentAuth.value?.userInfo?.role
  return roleNameMap[role] || '未知端'
})

const handleLogin = async () => {
  await formRef.value.validate()
  loading.value = true
  try {
    const data = await authApi.login(form.value)
    userStore.setAuth(data.token, data)
    ElMessage.success('登录成功')
    // 按角色进入对应端；带合法 redirect 时回到原目标页
    window.location.href = resolveTarget(data.role)
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    loading.value = false
  }
}

function enterCurrentHome() {
  const role = currentAuth.value?.userInfo?.role
  window.location.href = resolveTarget(role)
}

// 退出当前身份：清除跨端 Cookie 与本地缓存，回到未登录态
function handleLogout() {
  deleteCookie(AUTH_COOKIE_KEY)
  userStore.reset()
  currentAuth.value = null
  ElMessage.success('已退出当前身份，可重新登录')
}
</script>

<style>
* { margin: 0; padding: 0; box-sizing: border-box; }
body {
  min-height: 100vh;
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Microsoft YaHei', Arial, sans-serif;
  background:
    radial-gradient(58% 46% at 88% 8%, rgba(120, 180, 255, 0.45), transparent 62%),
    radial-gradient(50% 42% at 8% 90%, rgba(160, 120, 255, 0.4), transparent 64%),
    radial-gradient(42% 32% at 30% 12%, rgba(70, 220, 255, 0.28), transparent 60%),
    linear-gradient(150deg, #18244f 0%, #233a7d 45%, #34296e 100%);
}
#app { min-height: 100vh; }
</style>

<style scoped>
.portal {
  max-width: 1080px;
  margin: 0 auto;
  min-height: 100vh;
  padding: 48px 24px 24px;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.portal-header {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 36px;
}
.logo-icon {
  font-size: 52px;
  color: #fff;
  background: linear-gradient(135deg, #4a6cf5 0%, #7b5ce5 55%, #a855f7 100%);
  border-radius: 16px;
  padding: 10px;
  box-shadow: 0 8px 24px rgba(47, 84, 235, 0.45);
}
.brand h1 { font-size: 32px; color: #fff; text-shadow: 0 2px 10px rgba(0, 0, 0, 0.2); }
.brand p { color: rgba(255, 255, 255, 0.72); margin-top: 4px; }
.portal-body { width: 100%; display: flex; flex-direction: column; align-items: center; }

.identity-banner {
  width: 100%;
  max-width: 480px;
  background: #fff;
  border-radius: 14px;
  padding: 16px 22px;
  margin-bottom: 22px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  box-shadow: 0 6px 22px rgba(0, 0, 0, 0.08);
  flex-wrap: wrap;
}
.identity-info { display: flex; align-items: center; gap: 14px; }
.identity-avatar { background: #2f54eb; color: #fff; }
.identity-title { font-size: 16px; font-weight: 700; color: #1f2d3d; display: flex; align-items: center; gap: 8px; }
.identity-tag { margin-left: 2px; }
.identity-sub { color: #8492a6; margin-top: 4px; font-size: 13px; }
.identity-actions { display: flex; gap: 10px; }

.login-card {
  position: relative;
  width: 440px;
  background: #fff;
  border-radius: 18px;
  padding: 36px 34px 28px;
  box-shadow:
    0 4px 12px rgba(30, 41, 92, 0.2),
    0 16px 48px rgba(30, 41, 92, 0.28),
    0 32px 72px rgba(74, 108, 245, 0.18);
  transform: translateY(0);
  transition: transform 0.35s cubic-bezier(0.22, 0.61, 0.36, 1), box-shadow 0.35s ease;
  overflow: hidden;
}
.login-card::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  width: 100%;
  height: 5px;
  background: linear-gradient(90deg, #4a6cf5 0%, #7b5ce5 35%, #a855f7 65%, #f472b6 100%);
}
.login-card:hover {
  transform: translateY(-8px);
  box-shadow:
    0 6px 16px rgba(30, 41, 92, 0.22),
    0 22px 60px rgba(30, 41, 92, 0.32),
    0 40px 90px rgba(74, 108, 245, 0.28);
}
.login-sub { font-size: 13px; color: #8492a6; text-align: center; margin: 0 0 26px; }
.login-btn {
  width: 100%;
  border: none;
  background: linear-gradient(135deg, #4a6cf5 0%, #7b5ce5 50%, #a855f7 100%);
  --el-button-hover-bg-color: linear-gradient(135deg, #5a7bf6 0%, #8a6df0 50%, #b266f8 100%);
  --el-button-active-bg-color: linear-gradient(135deg, #3f5ce0 0%, #6f50d5 50%, #9448e0 100%);
  --el-button-color: #fff;
  box-shadow: 0 6px 18px rgba(74, 108, 245, 0.35);
  transition: box-shadow 0.3s ease, transform 0.3s ease, filter 0.3s ease;
}
.login-btn:hover {
  box-shadow: 0 10px 28px rgba(124, 92, 245, 0.5);
  filter: brightness(1.05);
  transform: translateY(-1px);
}
.account-tip {
  margin-top: 24px;
  padding: 12px 14px;
  border-radius: 10px;
  background: linear-gradient(135deg, #f6f9ff 0%, #faf6ff 100%);
  border: 1px solid #e8ebff;
  font-size: 12px;
  color: #55617a;
  line-height: 1.9;
}
.tip-title { font-weight: 600; color: #5b6fd8; margin-bottom: 2px; }
.tip-rows > div { display: flex; align-items: center; }
.tip-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-width: 64px;
  font-weight: 600;
}
.tip-label::before {
  content: '';
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: currentColor;
  flex-shrink: 0;
}
.tip-rows > div:nth-child(1) .tip-label { color: #2f54eb; }
.tip-rows > div:nth-child(2) .tip-label { color: #fa8c16; }
.tip-rows > div:nth-child(3) .tip-label { color: #722ed1; }

.footer-note {
  margin-top: 30px;
  color: rgba(255, 255, 255, 0.55);
  font-size: 13px;
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: center;
}
.footer-label { color: rgba(255, 255, 255, 0.55); }
.quick-link {
  color: #a8c4ff;
  text-decoration: none;
  padding: 4px 12px;
  border-radius: 999px;
  border: 1px solid rgba(168, 196, 255, 0.35);
  transition: background 0.2s ease, color 0.2s ease, border-color 0.2s ease;
}
.quick-link:hover {
  background: rgba(168, 196, 255, 0.16);
  color: #fff;
  border-color: rgba(168, 196, 255, 0.7);
}
@media (max-width: 520px) {
  .login-card { width: 100%; }
}
</style>
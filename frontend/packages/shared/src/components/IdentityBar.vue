<script setup>
import { computed } from 'vue'
import { useUserStore } from '../stores/user'
import { AUTH_COOKIE_KEY, getCookie, deleteCookie, PORTAL_ORIGIN } from '../utils'
import { Back } from '@element-plus/icons-vue'

/**
 * 登录页身份条（三端共享）
 * 常驻提供「返回统一登录入口」入口；有跨端身份时展示「当前身份」并支持：
 * - 当前身份与本端期望角色匹配：提供「进入本端首页」「退出该身份」
 * - 当前身份为其他角色：提供「切换身份」「退出该身份」
 * 未检测到跨端身份时仅显示返回入口，正常登录注册流程不受影响。
 * placement：'top' 置于登录卡片顶部（注册页场景）；'bottom' 置于登录按钮正下方（登录页场景）。
 */
const props = defineProps({
  expectRole: { type: String, default: '' },
  placement: { type: String, default: 'top' }
})

const userStore = useUserStore()

const roleNameMap = { STUDENT: '学生端', MERCHANT: '商家端', ADMIN: '管理端' }

const currentAuth = computed(() => {
  const raw = getCookie(AUTH_COOKIE_KEY)
  if (!raw) return null
  try {
    const parsed = JSON.parse(raw)
    return parsed && parsed.token ? parsed : null
  } catch (e) {
    return null
  }
})

const roleText = computed(() => roleNameMap[currentAuth.value?.userInfo?.role] || '其他身份')
const isOwnRole = computed(() => !!props.expectRole && currentAuth.value?.userInfo?.role === props.expectRole)
const isOtherRole = computed(() => !!currentAuth.value && !isOwnRole.value)

function enterHome() {
  window.location.href = '/'
}

function backToPortal() {
  window.location.href = PORTAL_ORIGIN
}

function logoutIdentity() {
  deleteCookie(AUTH_COOKIE_KEY)
  userStore.reset()
  window.location.href = PORTAL_ORIGIN
}
</script>

<template>
  <div class="identity-bar" :class="placement === 'bottom' ? 'is-bottom' : 'is-top'">
    <div class="back-row">
      <el-link type="primary" :underline="false" class="back-link" @click="backToPortal">
        <el-icon><Back /></el-icon>
        <span>返回统一登录入口</span>
      </el-link>
    </div>
    <template v-if="currentAuth">
      <div class="identity-content">
        <div class="identity-text">
          <span class="current-label">当前身份：</span>
          <span class="current-role">{{ currentAuth.userInfo?.nickname || '用户' }}（{{ roleText }}）</span>
        </div>
        <div class="identity-actions">
          <template v-if="isOwnRole">
            <el-button size="small" type="primary" plain @click="enterHome">进入{{ roleText }}</el-button>
          </template>
          <template v-else-if="isOtherRole">
            <el-button size="small" text bg @click="backToPortal">切换身份</el-button>
          </template>
          <el-button size="small" type="danger" plain @click="logoutIdentity">退出该身份</el-button>
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.identity-bar {
  border-radius: 8px;
  border: 1px solid #ffe1c8;
  background: rgba(255, 248, 242, 0.92);
  padding: 8px 14px;
}
.identity-bar.is-top {
  margin-bottom: 18px;
}
.identity-bar.is-bottom {
  margin-top: 18px;
}
.back-row {
  display: flex;
  align-items: center;
}
.back-link {
  font-size: 13px;
  cursor: pointer;
}
.back-link .el-icon {
  vertical-align: -2px;
  margin-right: 4px;
}
.identity-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px dashed #ffe1c8;
}
.identity-text {
  font-size: 13px;
  color: #666;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.current-label { color: #999; }
.current-role { color: #ff7315; font-weight: 600; }
.identity-actions { flex-shrink: 0; }
</style>
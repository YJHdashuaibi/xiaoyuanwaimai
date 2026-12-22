import { defineStore } from 'pinia'
import { AUTH_COOKIE_KEY, getCookie, setCookie, deleteCookie } from '../utils'

/**
 * 全局登录态（跨端复用，接口设计文档 §1.2 JWT Bearer）
 * - token/用户信息持久化到 localStorage（本端缓存）+ Cookie（跨端身份信号）
 * - Cookie 为三端共享的"当前身份"信号源：登录写 Cookie、退出清 Cookie，
 *   总端门户据此展示当前身份并可执行"退出该身份"实现三端来回切换
 */
const TOKEN_KEY = 'xywm_token'
const USER_KEY = 'xywm_user'

function readCookieAuth() {
  const raw = getCookie(AUTH_COOKIE_KEY)
  if (!raw) return null
  try {
    const parsed = JSON.parse(raw)
    if (parsed && parsed.token) return parsed
  } catch (e) {
    /* 忽略损坏的 Cookie */
  }
  return null
}

export const useUserStore = defineStore('user', {
  state: () => {
    // Cookie 为权威登录态：有则同步到本端缓存；缺失视为已登出并清理本端残留，保证总端退出后各端同步失效
    const cookieAuth = readCookieAuth()
    if (cookieAuth) {
      localStorage.setItem(TOKEN_KEY, cookieAuth.token)
      if (cookieAuth.userInfo) localStorage.setItem(USER_KEY, JSON.stringify(cookieAuth.userInfo))
      return { token: cookieAuth.token, userInfo: cookieAuth.userInfo || null }
    }
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
    return { token: '', userInfo: null }
  },
  getters: {
    isLoggedIn: (state) => !!state.token,
    role: (state) => state.userInfo?.role || '',
    userId: (state) => state.userInfo?.userId || state.userInfo?.id || null
  },
  actions: {
    setAuth(token, userInfo) {
      this.token = token
      this.userInfo = userInfo
      localStorage.setItem(TOKEN_KEY, token)
      localStorage.setItem(USER_KEY, JSON.stringify(userInfo))
      setCookie(AUTH_COOKIE_KEY, JSON.stringify({ token, userInfo }))
    },
    setUserInfo(info) {
      this.userInfo = { ...this.userInfo, ...info }
      localStorage.setItem(USER_KEY, JSON.stringify(this.userInfo))
      setCookie(AUTH_COOKIE_KEY, JSON.stringify({ token: this.token, userInfo: this.userInfo }))
    },
    reset() {
      this.token = ''
      this.userInfo = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      deleteCookie(AUTH_COOKIE_KEY)
    }
  }
})
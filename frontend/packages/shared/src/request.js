import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from './stores/user'

/**
 * 统一 Axios 实例（复用各端 /api，符合接口设计文档 §1.1）
 * - BaseURL: '/api'，开发环境由 Vite 代理转发
 * - 请求拦截：自动携带 JWT Bearer Token
 * - 响应拦截：统一 Result{code,message,data} 解析，非 200 集中提示
 */
const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

// 请求拦截：附加 JWT（接口设计文档 §1.2）
request.interceptors.request.use(
  (config) => {
    const userStore = useUserStore()
    if (userStore.token) {
      config.headers.Authorization = `Bearer ${userStore.token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截：统一 Result 处理
request.interceptors.response.use(
  (response) => {
    // 文件流（下载）原样返回
    if (response.config.responseType === 'blob') {
      return response
    }
    const result = response.data
    if (result && typeof result.code !== 'undefined') {
      if (result.code === 200) {
        return result.data
      }
      if (result.code === 401) {
        // token 失效：清除登录态并跳登录页（接口文档 §2.1）
        const userStore = useUserStore()
        userStore.reset()
        ElMessage.error(result.message || '登录已过期，请重新登录')
        if (!window.__LOGIN_REDIRECTING__) {
          window.__LOGIN_REDIRECTING__ = true
          setTimeout(() => {
            window.location.href = '/login'
            window.__LOGIN_REDIRECTING__ = false
          }, 300)
        }
        return Promise.reject(new Error(result.message || 'Unauthorized'))
      }
      if (result.code === 403) {
        ElMessage.error(result.message || '无权限访问')
        return Promise.reject(new Error(result.message || 'Forbidden'))
      }
      ElMessage.error(result.message || '操作失败')
      return Promise.reject(new Error(result.message || '请求失败'))
    }
    return result
  },
  (error) => {
    const msg = error.response?.data?.message
    if (error.response?.status === 401) {
      const userStore = useUserStore()
      userStore.reset()
      if (!window.__LOGIN_REDIRECTING__) {
        window.__LOGIN_REDIRECTING__ = true
        setTimeout(() => {
          window.location.href = '/login'
          window.__LOGIN_REDIRECTING__ = false
        }, 300)
      }
    } else {
      ElMessage.error(msg || '网络异常，请稍后重试')
    }
    return Promise.reject(error)
  }
)

export default request
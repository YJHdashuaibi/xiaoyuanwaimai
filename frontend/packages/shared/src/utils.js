/**
 * 通用工具函数（接口设计文档 §1.5：金额以分为单位整数、时间 yyyy-MM-dd HH:mm:ss）
 */

// 总端门户地址（三端退出后跳回，便于切换身份）
export const PORTAL_ORIGIN = `${location.protocol}//${location.hostname}:8090`

/**
 * 默认示例头像（内置 SVG 示例图，data URI 免静态资源部署）
 * 未设置头像 / 图片加载失败时的统一兜底展示，学生端首页、Tabbar、我的页复用
 */
export const DEFAULT_AVATAR = `data:image/svg+xml;charset=utf-8,${encodeURIComponent(`
<svg xmlns="http://www.w3.org/2000/svg" width="120" height="120" viewBox="0 0 120 120">
  <defs>
    <linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0%" stop-color="#ff9a56"/>
      <stop offset="100%" stop-color="#e8461b"/>
    </linearGradient>
  </defs>
  <rect width="120" height="120" fill="url(#g)"/>
  <circle cx="60" cy="44" r="19" fill="#fff" opacity="0.95"/>
  <path d="M20 106 a40 40 0 0 1 80 0 z" fill="#fff" opacity="0.95"/>
</svg>
`)}`

// 跨端登录态 Cookie 键（同域 localhost 不区分端口，用于三端共享当前身份）
export const AUTH_COOKIE_KEY = 'xywm_auth'

export function getCookie(name) {
  const m = document.cookie.match(new RegExp('(?:^|;\\s*)' + name + '=([^;]*)'))
  return m ? decodeURIComponent(m[1]) : ''
}

export function setCookie(name, value, hours = 24) {
  const d = new Date()
  d.setTime(d.getTime() + hours * 3600 * 1000)
  document.cookie = `${name}=${encodeURIComponent(value)}; path=/; expires=${d.toUTCString()}`
}

export function deleteCookie(name) {
  document.cookie = `${name}=; path=/; expires=Thu, 01 Jan 1970 00:00:00 GMT`
}

/**
 * 分 -> 元（展示用）。1500 -> '15.00'，100 -> '1.00'
 * @param {number|string} fen
 * @returns {string}
 */
export function fenToYuan(fen) {
  if (fen === null || fen === undefined || fen === '') return '0.00'
  const num = Number(fen)
  if (Number.isNaN(num)) return '0.00'
  const abs = Math.abs(num)
  const yuan = Math.floor(abs / 100)
  const cents = Math.floor(abs % 100)
  const sign = num < 0 ? '-' : ''
  return `${sign}${yuan}.${String(cents).padStart(2, '0')}`
}

/**
 * 分 -> 元（数值，用于计算显示）
 */
export function fenToYuanNum(fen) {
  return Number(Number(fen) / 100)
}

/**
 * 元（可带小数）-> 分（提交给后端）
 */
export function yuanToFen(yuan) {
  return Math.round(Number(yuan) * 100)
}

/**
 * 时间字符串展示（后端已 yyyy-MM-dd HH:mm:ss，直接返回；空则占位）
 */
export function formatTime(value, fallback = '-') {
  if (!value) return fallback
  return String(value)
}

/**
 * 复制文本（浏览器剪贴板，用于口令等场景）
 */
export async function copyText(text) {
  try {
    await navigator.clipboard.writeText(text)
  } catch (e) {
    const ta = document.createElement('textarea')
    ta.value = text
    document.body.appendChild(ta)
    ta.select()
    document.execCommand('copy')
    document.body.removeChild(ta)
  }
}

/**
 * 生成订单幂等键 orderNo：yyyyMMddHHmmssSSS + 4位随机（接口设计文档 §4.10）
 */
export function genOrderNo() {
  const now = new Date()
  const pad = (n, l = 2) => String(n).padStart(l, '0')
  const ts = `${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}` +
    `${pad(now.getHours())}${pad(now.getMinutes())}${pad(now.getSeconds())}` +
    `${pad(now.getMilliseconds(), 3)}`
  const rand = `${Math.floor(1000 + Math.random() * 9000)}`
  return ts + rand
}
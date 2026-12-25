/**
 * 校园外卖共享层（三端复用）
 * 统一 Axios、登录态 store、枚举字典、工具函数与全部 API 封装
 */
export { default as request } from './request'
export * from './enums'
export * from './utils'
export { useUserStore } from './stores/user'

export * as authApi from './api/auth'
export * as marketApi from './api/market'
export * as orderApi from './api/order'
export * as merchantApi from './api/merchant'
export * as shopApi from './api/shop'
export * as reviewApi from './api/review'
export * as adminApi from './api/admin'
export * as couponApi from './api/coupon'
export * as memberApi from './api/member'
export { uploadFile, buildFormData } from './api/file'
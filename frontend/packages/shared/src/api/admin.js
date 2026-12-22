import request from '../request'

/**
 * 后台管理（接口清单 60~65，M09，管理员）
 */

// 60. 用户管理列表
export function listAdminUsers(params) {
  return request.get('/admin/user', { params })
}

// 61. 封禁/解封用户
export function setUserStatus(id, status) {
  return request.put(`/admin/user/${id}/status`, { status })
}

// 62. 商家管理列表
export function listAdminShops(params) {
  return request.get('/admin/shop', { params })
}

// 63. 启用/停用店铺
export function setShopStatus(id, status) {
  return request.put(`/admin/shop/${id}/status`, { status })
}

// 64. 订单监管查询
export function listAdminOrders(params) {
  return request.get('/admin/order', { params })
}

// 65. 平台运营总览
export function getOverview() {
  return request.get('/admin/statistics/overview')
}
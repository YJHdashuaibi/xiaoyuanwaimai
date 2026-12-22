import request from '../request'

/**
 * 浏览检索（接口清单 34~37，M05）+ 购物车（接口清单 38~42，M06 + ）
 */

// 34. 商家列表（学生端）
export function getShopList(params) {
  return request.get('/market/shop', { params })
}

// 35. 商家详情
export function getShopDetail(id) {
  return request.get(`/market/shop/${id}`)
}

// 36. 商家菜单（含菜品）
export function getShopMenu(id) {
  return request.get(`/market/shop/${id}/menu`)
}

// 37. 菜品搜索
export function searchDish(params) {
  return request.get('/market/dish', { params })
}

// 38. 我的购物车（按店铺分组）
export function getCart() {
  return request.get('/cart')
}

// 39. 加入购物车
export function addCartItem(data) {
  return request.post('/cart/item', data)
}

// 40. 修改购物车数量
export function updateCartItem(id, data) {
  return request.put(`/cart/item/${id}`, data)
}

// 41. 删除购物车条目
export function deleteCartItem(id) {
  return request.delete(`/cart/item/${id}`)
}

// 42. 清空购物车
export function clearCart() {
  return request.delete('/cart')
}
import request from '../request'

/**
 * 下单与支付（接口清单 43~44，M06）、用户订单（接口清单 45~48，M07）、
 * 商家订单（接口清单 49~53，M07）
 */

// 43. 提交订单（幂等）
export function submitOrder(data) {
  return request.post('/order/submit', data)
}

// 44. 模拟支付（支付密码固定 123456）
export function payOrder(data) {
  return request.post('/payment/pay', data)
}

// 44.1 模拟钱包查询（FR-06-05：余额恒定充足）
export function getMockWallet() {
  return request.get('/payment/wallet')
}

// 45. 我的订单列表（学生）
export function getMyOrderList(params) {
  return request.get('/order/list', { params })
}

// 46. 订单详情（含状态时间线）
export function getOrderDetail(id) {
  return request.get(`/order/${id}`)
}

// 47. 取消订单
export function cancelOrder(id) {
  return request.post(`/order/${id}/cancel`)
}

// 48. 确认收货
export function completeOrder(id) {
  return request.post(`/order/${id}/complete`)
}

// 49. 本店订单列表（商家）
export function getMerchantOrderList(params) {
  return request.get('/merchant/order/list', { params })
}

// 50. 本店订单详情（商家）
export function getMerchantOrderDetail(id) {
  return request.get(`/merchant/order/${id}`)
}

// 51. 接单（商家）
export function acceptOrder(id) {
  return request.post(`/merchant/order/${id}/accept`)
}

// 52. 出餐/配送（商家）
export function deliverOrder(id) {
  return request.post(`/merchant/order/${id}/deliver`)
}

// 53. 今日营业统计（商家）
export function getMerchantOrderStatistics() {
  return request.get('/merchant/order/statistics')
}
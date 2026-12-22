import request from '../request'

/**
 * 评价与投诉（接口清单 54~59，M08）
 */

// 54. 提交订单评价
export function submitReview(data) {
  return request.post('/review', data)
}

// 55. 商家评价列表
export function getShopReviews(shopId, params) {
  return request.get(`/review/shop/${shopId}`, { params })
}

// 56. 提交投诉
export function submitComplaint(data) {
  return request.post('/review/complaint', data)
}

// 57. 我的投诉列表
export function getMyComplaints(params) {
  return request.get('/review/complaint/mine', { params })
}

// 58. 投诉处理列表（管理员）
export function listComplaints(params) {
  return request.get('/admin/complaint', { params })
}

// 59. 处理投诉（管理员）
export function handleComplaint(id, data) {
  return request.post(`/admin/complaint/${id}/handle`, data)
}
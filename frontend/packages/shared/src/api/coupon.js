import request from '../request'

/**
 * 优惠券（B-05 满减/优惠券）
 * 商家发布/管理本店满减券；学生端按商家查询生效中券
 */

// 商家：发布满减优惠券（金额单位：分）
export function createCoupon(data) {
  return request.post('/merchant/coupon', data)
}

// 商家：本店优惠券列表
export function listMyCoupons() {
  return request.get('/merchant/coupon')
}

// 商家：停用/启用券 status 1=生效 0=停用
export function switchCouponStatus(id, status) {
  return request.put(`/merchant/coupon/${id}/status`, null, { params: { status } })
}

// 商家：删除券
export function deleteCoupon(id) {
  return request.delete(`/merchant/coupon/${id}`)
}

// 学生端：商家生效中优惠券列表
export function getShopCoupons(shopId) {
  return request.get(`/market/shop/${shopId}/coupons`)
}
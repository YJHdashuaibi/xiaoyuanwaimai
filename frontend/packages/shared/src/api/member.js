import request from '../request'

/**
 * 会员（B-10 会员服务，仅学生）
 */

// 查询我的会员状态
export function getMyMember() {
  return request.get('/member/my')
}

// 开通/续期会员（cycleType：MONTH=月度 YEAR=年度）
export function openMember(cycleType) {
  return request.post('/member/open', { cycleType })
}

// 会员中心：全平台生效中会员专享券列表（含店铺名称）
export function getMemberCoupons() {
  return request.get('/member/coupons')
}
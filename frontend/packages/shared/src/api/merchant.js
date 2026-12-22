import request from '../request'

/**
 * 商家入驻（接口清单 11~21，M02）
 */

// 11. 提交入驻申请（multipart：表单字段 + certTypes + certFiles）
export function submitApply(formData) {
  return request.post('/merchant/apply', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 12. 查询我的入驻状态
export function getApplyStatus() {
  return request.get('/merchant/apply/status')
}

// 13. 入驻申请详情（商家）
export function getApplyDetail(id) {
  return request.get(`/merchant/apply/${id}`)
}

// 14. 待审核入驻申请列表（管理员）
export function listMerchantApply(params) {
  return request.get('/admin/audit/merchant-apply', { params })
}

// 15. 入驻申请详情（管理员）
export function getMerchantApplyDetail(id) {
  return request.get(`/admin/audit/merchant-apply/${id}`)
}

// 16. 审核通过入驻（管理员）
export function auditApplyApprove(id) {
  return request.post(`/admin/audit/merchant-apply/${id}/approve`)
}

// 17. 审核驳回入驻（管理员）
export function auditApplyReject(id, data) {
  return request.post(`/admin/audit/merchant-apply/${id}/reject`, data)
}

// 18. 资质变更待复核列表（管理员）
export function listShopCertReview(params) {
  return request.get('/admin/audit/shop', { params })
}

// 19. 资质变更审核通过（管理员）
export function auditShopCertApprove(id) {
  return request.post(`/admin/audit/shop/${id}/approve`)
}

// 20. 资质变更审核驳回（管理员）
export function auditShopCertReject(id, data) {
  return request.post(`/admin/audit/shop/${id}/reject`, data)
}

// 21. 审核记录查询（管理员）
export function listAuditRecords(params) {
  return request.get('/admin/audit/records', { params })
}
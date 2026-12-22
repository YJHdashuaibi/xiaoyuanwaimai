import request from '../request'

/**
 * 认证与用户（接口清单 1~10，M01）
 */

// 1. 用户注册（公开）
export function register(data) {
  return request.post('/auth/register', data)
}

// 2. 用户登录（公开）
export function login(data) {
  return request.post('/auth/login', data)
}

// 3. 获取当前用户信息
export function getMyInfo() {
  return request.get('/user/info')
}

// 4. 修改个人信息
export function updateMyInfo(data) {
  return request.put('/user/info', data)
}

// 5. 修改密码
export function changePassword(data) {
  return request.put('/user/password', data)
}

// 6. 收货地址列表
export function getAddressList() {
  return request.get('/user/address')
}

// 7. 新增收货地址
export function addAddress(data) {
  return request.post('/user/address', data)
}

// 8. 修改收货地址
export function updateAddress(id, data) {
  return request.put(`/user/address/${id}`, data)
}

// 9. 删除收货地址
export function deleteAddress(id) {
  return request.delete(`/user/address/${id}`)
}

// 10. 设为默认地址
export function setDefaultAddress(id) {
  return request.put(`/user/address/${id}/default`)
}
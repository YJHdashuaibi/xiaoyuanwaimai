import request from '../request'

/**
 * 店铺管理（接口清单 22~25，M03，商家）+ 菜单管理（接口清单 26~33，M04，商家）
 */

// 22. 获取我的店铺（商家）
export function getMyShop() {
  return request.get('/merchant/shop')
}

// 23. 修改店铺基础信息（商家）
export function updateShopInfo(data) {
  return request.put('/merchant/shop', data)
}

// 24. 切换营业状态（商家）
export function switchBusinessStatus(data) {
  return request.put('/merchant/shop/business-status', data)
}

// 25. 提交资质变更（重新审核，multipart）
export function submitShopCert(formData) {
  return request.post('/merchant/shop/cert', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 26. 店铺菜品分类列表（商家）
export function getMenuCategories() {
  return request.get('/merchant/menu/category')
}

// 27. 新增菜品分类（商家）
export function addMenuCategory(data) {
  return request.post('/merchant/menu/category', data)
}

// 28. 修改菜品分类（商家）
export function updateMenuCategory(id, data) {
  return request.put(`/merchant/menu/category/${id}`, data)
}

// 29. 删除菜品分类（商家）
export function deleteMenuCategory(id) {
  return request.delete(`/merchant/menu/category/${id}`)
}

// 30. 店铺菜品列表（商家）
export function getShopDishList(params) {
  return request.get('/merchant/menu/dish', { params })
}

// 31. 新增菜品（商家）
export function addDish(data) {
  return request.post('/merchant/menu/dish', data)
}

// 32. 修改菜品（商家）
export function updateDish(id, data) {
  return request.put(`/merchant/menu/dish/${id}`, data)
}

// 33. 菜品上下架（商家）
export function switchDishStatus(id, status) {
  return request.put(`/merchant/menu/dish/${id}/status`, { status })
}
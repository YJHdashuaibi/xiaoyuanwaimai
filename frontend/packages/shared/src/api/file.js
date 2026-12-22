import request from '../request'
import axios from 'axios'

/**
 * 通用文件上传（接口清单 66，POST /api/file/upload，登录用户）
 * 使用独立 axios 以免响应拦截器将 data 解包（已解包，这里统一返回 Result 结构对象）
 * @param {File} file 图片文件
 * @returns {Promise<{url:string}>}
 */
export async function uploadFile(file) {
  const form = new FormData()
  form.append('file', file)
  // 关闭 axios 默认 Content-Type，由浏览器自动带 multipart boundary
  const res = await request.post('/file/upload', form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
  return res
}

/**
 * 业务表单 multipart 提交辅助：
 * 场景：入驻申请/资质变更要求 certTypes(certType) + certFiles(图片文件) 并存。
 * 组件内部仅负责挑选文件，提交时构建 FormData。
 */
export function buildFormData(fields) {
  const form = new FormData()
  Object.entries(fields || {}).forEach(([k, v]) => {
    if (v === null || v === undefined) return
    if (Array.isArray(v)) {
      v.forEach((item) => {
        if (item instanceof Blob || item instanceof File) {
          form.append(k, item)
        } else if (item && typeof item === 'object') {
          form.append(k, JSON.stringify(item))
        } else {
          form.append(k, item)
        }
      })
    } else {
      form.append(k, v)
    }
  })
  return form
}

export { axios }
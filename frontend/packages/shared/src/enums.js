/**
 * 业务枚举字典（与接口设计文档 §5 附录一一对应）
 * label 用于界面展示（NFR-13 中文环境）
 */

// 角色（§5.1）
export const ROLE_MAP = {
  STUDENT: { label: '学生', tag: 'primary' },
  MERCHANT: { label: '商家', tag: 'warning' },
  ADMIN: { label: '管理员', tag: 'danger' }
}

// 订单状态（§5.2）
export const ORDER_STATUS_MAP = {
  PENDING_PAYMENT: { label: '待支付', tag: 'warning' },
  PENDING_ACCEPT: { label: '待接单', tag: 'primary' },
  PREPARING: { label: '制作中', tag: 'primary' },
  DELIVERING: { label: '配送中', tag: 'primary' },
  COMPLETED: { label: '已完成', tag: 'success' },
  CANCELLED: { label: '已取消', tag: 'info' }
}

// 审核状态（§5.3）
export const AUDIT_STATUS_MAP = {
  PENDING: { label: '待审核', tag: 'warning' },
  APPROVED: { label: '审核通过', tag: 'success' },
  REJECTED: { label: '已驳回', tag: 'danger' },
  PENDING_REVIEW: { label: '资质待复核', tag: 'warning' }
}

// 投诉状态（§5.4）
export const COMPLAINT_STATUS_MAP = {
  PENDING: { label: '待处理', tag: 'warning' },
  PROCESSING: { label: '处理中', tag: 'primary' },
  RESOLVED: { label: '已解决', tag: 'success' },
  REJECTED: { label: '已驳回', tag: 'info' }
}

// 店铺分类（§5.5）
export const SHOP_CATEGORY_MAP = {
  FAST_FOOD: { label: '快餐' },
  DRINK: { label: '奶茶' },
  MEAL: { label: '简餐' },
  FRUIT: { label: '水果' },
  OTHER: { label: '其他' }
}

// 配送商圈（§5.6）：学生端定位切换配送区域，不同商圈展示不同可配送店铺
export const SHOP_ZONE_MAP = {
  SCHOOL_TOWN: { label: '大学城美食街' },
  SOUTH_GATE: { label: '南门商业广场' },
  NORTH_GATE: { label: '北门小吃街' }
}

// 投诉原因类型（§4.12）
export const COMPLAINT_REASON_MAP = {
  FOOD_SAFETY: { label: '食品安全' },
  SERVICE: { label: '服务问题' },
  DELIVERY: { label: '配送问题' },
  PRICE: { label: '价格问题' },
  OTHER: { label: '其他' }
}

// 资质类型（§4.4）
export const CERT_TYPE_MAP = {
  LICENSE: { label: '营业执照' },
  FOOD_CERT: { label: '食品经营许可证' }
}

// 配菜/自取类型（§4.10）
export const DELIVERY_TYPE_MAP = {
  SELF_DELIVERY: { label: '商家自送' },
  SELF_PICKUP: { label: '到店自取' }
}

// 审核目标类型（§4.5 audit records）
export const AUDIT_TARGET_MAP = {
  SHOP_APPLY: { label: '入驻申请' },
  SHOP_INFO: { label: '店铺资质变更' }
}

// 审核动作（§4.5）
export const AUDIT_ACTION_MAP = {
  APPROVE: { label: '通过' },
  REJECT: { label: '驳回' }
}

// 投诉处理动作（§4.12 handle）
export const COMPLAINT_ACTION_MAP = {
  NONE: { label: '仅记录结论' },
  WARN: { label: '责令整改' },
  OFF_SHELF: { label: '下架店铺' }
}

/**
 * 通用字典映射辅助：value -> 中文 label
 */
export function mapLabel(map, value, fallback = '-') {
  if (value === null || value === undefined || value === '') return fallback
  return map[value]?.label ?? String(value)
}
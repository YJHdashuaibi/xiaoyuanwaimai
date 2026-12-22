package com.example.xiaoyuanwaimai.common.constant;

/**
 * 审核域常量（数据库设计文档 §5.3~5.5，D-11）
 * auditStatus / targetType / action / certType 枚举值统一在此收敛
 */
public final class AuditConstant {

    /** 审核状态：待审核 */
    public static final String STATUS_PENDING = "PENDING";

    /** 审核状态：通过 */
    public static final String STATUS_APPROVED = "APPROVED";

    /** 审核状态：驳回 */
    public static final String STATUS_REJECTED = "REJECTED";

    /** 审核状态：资质变更待复核 */
    public static final String STATUS_PENDING_REVIEW = "PENDING_REVIEW";

    /** 审核对象类型：商家入驻申请 */
    public static final String TARGET_SHOP_APPLY = "SHOP_APPLY";

    /** 审核对象类型：店铺资质变更 */
    public static final String TARGET_SHOP_INFO = "SHOP_INFO";

    /** 审核动作：通过 */
    public static final String ACTION_APPROVE = "APPROVE";

    /** 审核动作：驳回 */
    public static final String ACTION_REJECT = "REJECT";

    /** 资质类型：营业执照 */
    public static final String CERT_LICENSE = "LICENSE";

    /** 资质类型：食品经营许可证 */
    public static final String CERT_FOOD = "FOOD_CERT";

    /** 店铺分类：快餐 */
    public static final String CATEGORY_FAST_FOOD = "FAST_FOOD";

    /** 店铺分类：奶茶 */
    public static final String CATEGORY_DRINK = "DRINK";

    /** 店铺分类：简餐 */
    public static final String CATEGORY_MEAL = "MEAL";

    /** 店铺分类：水果 */
    public static final String CATEGORY_FRUIT = "FRUIT";

    /** 店铺分类：其他 */
    public static final String CATEGORY_OTHER = "OTHER";

    private AuditConstant() {
    }
}
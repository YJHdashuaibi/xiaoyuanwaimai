package com.example.xiaoyuanwaimai.order.constant;

/**
 * 订单状态机常量（接口设计文档 §5.2 / 系统设计文档 §5.4 / 数据库设计文档 §5.10）
 * 六态：PENDING_PAYMENT → PENDING_ACCEPT → PREPARING → DELIVERING → COMPLETED；可取消 → CANCELLED
 */
public final class OrderStateConstant {

    /** 待支付 */
    public static final String PENDING_PAYMENT = "PENDING_PAYMENT";

    /** 待接单（已支付） */
    public static final String PENDING_ACCEPT = "PENDING_ACCEPT";

    /** 制作中 */
    public static final String PREPARING = "PREPARING";

    /** 配送中 */
    public static final String DELIVERING = "DELIVERING";

    /** 已完成 */
    public static final String COMPLETED = "COMPLETED";

    /** 已取消 */
    public static final String CANCELLED = "CANCELLED";

    private OrderStateConstant() {
    }
}
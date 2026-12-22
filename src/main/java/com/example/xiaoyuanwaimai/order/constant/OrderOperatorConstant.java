package com.example.xiaoyuanwaimai.order.constant;

/**
 * 订单状态日志操作方常量（数据库设计文档 §5.12，order_status_log.operator_type）
 * USER/MERCHANT/SYSTEM/ADMIN
 */
public final class OrderOperatorConstant {

    /** 用户 */
    public static final String USER = "USER";

    /** 商家 */
    public static final String MERCHANT = "MERCHANT";

    /** 系统（如超时取消，operator_id 为 NULL） */
    public static final String SYSTEM = "SYSTEM";

    /** 管理员 */
    public static final String ADMIN = "ADMIN";

    private OrderOperatorConstant() {
    }
}
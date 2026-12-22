package com.example.xiaoyuanwaimai.order.constant;

/**
 * 订单配送方式常量（数据库设计文档 §5.10，orders.delivery_type；FR-07-03）
 * SELF_DELIVERY(商家自送，收配送费) / SELF_PICKUP(自取，配送费=0)
 */
public final class DeliveryTypeConstant {

    /** 商家自送 */
    public static final String SELF_DELIVERY = "SELF_DELIVERY";

    /** 自取 */
    public static final String SELF_PICKUP = "SELF_PICKUP";

    private DeliveryTypeConstant() {
    }
}
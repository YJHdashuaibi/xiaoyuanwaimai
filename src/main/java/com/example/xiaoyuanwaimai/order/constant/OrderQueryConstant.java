package com.example.xiaoyuanwaimai.order.constant;

/**
 * 订单列表查询状态筛选值常量（接口设计文档 §4.10/§4.11，FR-07-05）
 * 注意：非订单状态机六态，而是列表筛选项；status 不传=全部
 */
public final class OrderQueryConstant {

    /** 学生端：进行中（待支付/待接单/制作中/配送中） */
    public static final String PROCESSING = "PROCESSING";

    /** 商家端：新单（待接单） */
    public static final String NEW = "NEW";

    /** 商家端：进行中（制作中/配送中） */
    public static final String PROCESSING_MERCHANT = "PROCESSING";

    private OrderQueryConstant() {
    }
}
package com.example.xiaoyuanwaimai.order.vo;

import lombok.Data;

/**
 * 提交订单响应 VO（接口清单 43，FR-07-01）
 * createTime 字符串格式 yyyy-MM-dd HH:mm:ss（D-01 时间契约）
 */
@Data
public class OrderSubmitVO {

    /** 订单 id */
    private Long id;

    /** 订单号 */
    private String orderNo;

    /** 菜品小计（分） */
    private Long dishAmount;

    /** 配送费（分） */
    private Long deliveryFee;

    /** 使用的优惠券 id（未用券为 null，B-05） */
    private Long couponId;

    /** 优惠券名称快照（未用券为 null） */
    private String couponName;

    /** 优惠金额（分），即满减减免额 */
    private Long couponDiscount;

    /** 实付总额（分 = dish_amount + delivery_fee - coupon_discount，NFR-09） */
    private Long totalAmount;

    /** 状态：PENDING_PAYMENT（待支付） */
    private String status;

    /** 创建时间 yyyy-MM-dd HH:mm:ss */
    private String createTime;
}
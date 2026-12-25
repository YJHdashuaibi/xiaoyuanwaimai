package com.example.xiaoyuanwaimai.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单实体（数据库设计文档 §5.10 orders 表，M06/M07）
 * orderNo 为幂等键（uk_orders_order_no，D-09）；version 乐观锁防并发流转（D-08，NFR-10）
 * 状态机六态见 OrderStateConstant
 */
@Data
@TableName("orders")
public class Orders {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 订单号（业务单号，幂等键，FR-07-01） */
    private String orderNo;

    /** 下单用户 → user.id（本人订单隔离） */
    private Long userId;

    /** 店铺 → shop.id */
    private Long shopId;

    /** 收货人（快照，取用户地址） */
    private String receiverName;

    /** 收货电话（快照） */
    private String receiverPhone;

    /** 配送地址（快照） */
    private String receiverAddress;

    /** 订单备注（如"不要辣"） */
    private String remark;

    /** SELF_DELIVERY(商家自送)/SELF_PICKUP(自取)（FR-07-03） */
    private String deliveryType;

    /** 配送优先级：1=会员优先配送（B-10，下单时按会员身份快照置 1） 0=普通 */
    private Integer priority;

    /** 菜品小计（分 = Σ明细 subtotal） */
    private Long dishAmount;

    /** 配送费（分） */
    private Long deliveryFee;

    /** 使用的优惠券 → coupon.id（无券为 NULL） */
    private Long couponId;

    /** 优惠券名称快照（FR-06-03 快照原则） */
    private String couponName;

    /** 优惠金额（分），即满减减免额 */
    private Long couponDiscount;

    /** 实付总额（分 = dish_amount + delivery_fee - coupon_discount，NFR-09） */
    private Long totalAmount;

    /** 状态机六态，见 OrderStateConstant */
    private String status;

    /** 乐观锁版本（D-08，防并发流转） */
    @Version
    private Integer version;

    /** 支付成功时间 */
    private LocalDateTime payTime;

    /** 商家接单时间（冗余展示/AI时间线） */
    private LocalDateTime acceptTime;

    /** 预计送达/可取时间 */
    private LocalDateTime estimatedTime;

    /** 取消原因/超时取消标记 */
    private String cancelReason;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
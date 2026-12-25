package com.example.xiaoyuanwaimai.order.vo;

import lombok.Data;

import java.util.List;

/**
 * 订单详情 VO（接口设计文档 §4.10 GET /api/order/{id} 响应，接口清单 46；§4.11 商家端复用接口 50）
 * 核心：items 明细快照 + statusLogs 状态时间线（FR-07-04）
 * receiverPhone 脱敏展示（NFR-07）
 */
@Data
public class OrderDetailVO {

    /** 订单 id */
    private Long id;

    /** 订单号 */
    private String orderNo;

    /** 店铺名称 */
    private String shopName;

    /** 实付总额（分 = dishAmount + deliveryFee，NFR-09） */
    private Long totalAmount;

    /** 菜品小计（分） */
    private Long dishAmount;

    /** 配送费（分） */
    private Long deliveryFee;

    /** 优惠券名称快照（未用券为 null，B-05） */
    private String couponName;

    /** 优惠金额（分），即满减减免额 */
    private Long couponDiscount;

    /** 状态机六态 */
    private String status;

    /** 配送优先级：1=会员优先配送（B-10） 0=普通 */
    private Integer priority;

    /** SELF_DELIVERY(自送)/SELF_PICKUP(自取) */
    private String deliveryType;

    /** 收货人（快照） */
    private String receiverName;

    /** 收货电话（脱敏 138****1111） */
    private String receiverPhone;

    /** 配送地址（快照） */
    private String receiverAddress;

    /** 订单备注 */
    private String remark;

    /** 预计送达/可取时间 yyyy-MM-dd HH:mm:ss */
    private String estimatedTime;

    /** 明细快照列表（D-07） */
    private List<OrderItemVO> items;

    /** 状态时间线（FR-07-04，D-08 全量留痕按时间升序） */
    private List<StatusLogVO> statusLogs;
}
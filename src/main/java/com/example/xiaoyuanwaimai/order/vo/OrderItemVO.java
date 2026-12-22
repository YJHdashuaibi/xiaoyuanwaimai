package com.example.xiaoyuanwaimai.order.vo;

import lombok.Data;

/**
 * 订单详情-明细项 VO（接口设计文档 §4.10 GET /api/order/{id} items，接口清单 46/50）
 * 快照字段：dishName 为下单时菜品名、dishPrice 为下单时单价（D-07，FR-07-01）
 */
@Data
public class OrderItemVO {

    /** 原菜品 id（菜品删除后仍保留快照，可空） */
    private Long dishId;

    /** 下单时菜品名称（快照） */
    private String dishName;

    /** 下单时单价（分，快照） */
    private Long dishPrice;

    /** 数量 */
    private Integer quantity;

    /** 小计（分 = dishPrice × quantity） */
    private Long subtotal;
}
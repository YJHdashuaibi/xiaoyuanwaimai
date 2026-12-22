package com.example.xiaoyuanwaimai.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单明细快照实体（数据库设计文档 §5.11 order_item 表，M07；D-07）
 * 下单时菜品名/单价/小计快照落库，菜品删除后仍保留（dish_id 可空）
 */
@Data
@TableName("order_item")
public class OrderItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属订单 → orders.id */
    private Long orderId;

    /** 原菜品 id（可空：菜品删除后仍保留快照） */
    private Long dishId;

    /** 下单时菜品名称（快照） */
    private String dishName;

    /** 图片快照 */
    private String dishImage;

    /** 下单时单价（分，快照） */
    private Long dishPrice;

    /** 数量 */
    private Integer quantity;

    /** 小计（分 = dish_price × quantity） */
    private Long subtotal;

    private LocalDateTime createTime;
}
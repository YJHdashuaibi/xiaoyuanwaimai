package com.example.xiaoyuanwaimai.cart.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 购物车条目实体（数据库设计文档 §5.9 cart_item 表，M06；D-15 服务端存储）
 * 同一用户同一菜品唯一（uk_cart_user_dish），重复添加自动累加 quantity（FR-06-01）
 */
@Data
@TableName("cart_item")
public class CartItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户 → user.id（本人数据隔离，身份取自 LoginUserContext） */
    private Long userId;

    /** 店铺 → shop.id（同一用户跨店购物车按店分组） */
    private Long shopId;

    /** 菜品 → dish.id */
    private Long dishId;

    /** 菜品名（冗余展示快照） */
    private String dishName;

    /** 图片（冗余） */
    private String dishImage;

    /** 加入时单价（分，冗余，下单时重新核价） */
    private Long dishPrice;

    /** 数量 */
    private Integer quantity;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
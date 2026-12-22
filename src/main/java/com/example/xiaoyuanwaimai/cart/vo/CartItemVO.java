package com.example.xiaoyuanwaimai.cart.vo;

import lombok.Data;

/**
 * 购物车条目 VO（接口清单 38 响应 items 元素）
 */
@Data
public class CartItemVO {

    /** 购物车条目 id */
    private Long id;

    /** 菜品 id */
    private Long dishId;

    /** 菜品名（冗余展示） */
    private String dishName;

    /** 菜品图片 */
    private String dishImage;

    /** 加入时单价（分） */
    private Long dishPrice;

    /** 数量 */
    private Integer quantity;
}
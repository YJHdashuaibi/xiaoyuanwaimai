package com.example.xiaoyuanwaimai.cart.vo;

import lombok.Data;

/**
 * 加入购物车响应 VO（接口清单 39）
 * data: { id, quantity }——id 为购物车条目 id，quantity 为累加后数量
 */
@Data
public class AddCartItemResultVO {

    /** 购物车条目 id */
    private Long id;

    /** 累加后数量 */
    private Integer quantity;
}
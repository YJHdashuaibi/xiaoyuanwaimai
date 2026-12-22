package com.example.xiaoyuanwaimai.cart.vo;

import lombok.Data;

import java.util.List;

/**
 * 购物车按店铺分组 VO（接口清单 38 响应元素，D-15）
 */
@Data
public class CartGroupVO {

    /** 店铺 id */
    private Long shopId;

    /** 店铺名称 */
    private String shopName;

    /** 该店铺下的购物车条目 */
    private List<CartItemVO> items;
}
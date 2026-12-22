package com.example.xiaoyuanwaimai.cart.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 加入购物车表单（接口清单 39，FR-06-01）
 * 同一菜品重复添加自动累加（uk_cart_user_dish 保证）
 */
@Data
public class AddCartItemForm {

    /** 菜品 id */
    @NotNull(message = "dishId 不能为空")
    private Long dishId;

    /** 数量 ≥1 */
    @NotNull(message = "quantity 不能为空")
    @Min(value = 1, message = "quantity 必须 ≥1")
    private Integer quantity;
}
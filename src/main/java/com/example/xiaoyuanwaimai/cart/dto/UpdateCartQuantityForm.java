package com.example.xiaoyuanwaimai.cart.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 修改购物车数量表单（接口清单 40）
 * quantity ≥1
 */
@Data
public class UpdateCartQuantityForm {

    /** 数量 ≥1 */
    @NotNull(message = "quantity 不能为空")
    @Min(value = 1, message = "quantity 必须 ≥1")
    private Integer quantity;
}
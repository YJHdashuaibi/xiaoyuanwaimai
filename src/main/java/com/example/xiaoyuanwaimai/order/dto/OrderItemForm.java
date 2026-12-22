package com.example.xiaoyuanwaimai.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 下单明细项（接口清单 43 items 元素，NFR-09）
 */
@Data
public class OrderItemForm {

    /** 菜品 id */
    @NotNull(message = "dishId 不能为空")
    private Long dishId;

    /** 数量 ≥1 */
    @NotNull(message = "quantity 不能为空")
    @Min(value = 1, message = "quantity 必须 ≥1")
    private Integer quantity;
}
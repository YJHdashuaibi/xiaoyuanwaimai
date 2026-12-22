package com.example.xiaoyuanwaimai.menu.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 菜品上下架请求（接口设计文档 §4.7 PUT /api/merchant/menu/dish/{id}/status）
 * status：1=上架 0=下架（FR-04-04）
 */
@Data
public class DishStatusRequest {

    @NotNull(message = "上下架状态不能为空")
    @Min(value = 0, message = "上下架状态取值不合法")
    @Max(value = 1, message = "上下架状态取值不合法")
    private Integer status;
}
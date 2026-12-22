package com.example.xiaoyuanwaimai.shop.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 切换营业状态请求（接口设计文档 §4.6 PUT /api/merchant/shop/business-status，接口清单 24）
 * businessStatus：1=营业中 0=休息中（FR-03-02）
 */
@Data
public class BusinessStatusRequest {

    @NotNull(message = "营业状态不能为空")
    @Min(value = 0, message = "营业状态取值不合法")
    @Max(value = 1, message = "营业状态取值不合法")
    private Integer businessStatus;
}
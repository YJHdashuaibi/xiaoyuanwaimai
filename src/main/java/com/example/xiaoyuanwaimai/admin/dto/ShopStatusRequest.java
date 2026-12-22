package com.example.xiaoyuanwaimai.admin.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 启用/停用店铺请求（接口设计文档 §4.13 PUT /api/admin/shop/{id}/status，接口清单 63）
 * status：1=启用 0=停用/下架违规店铺（FR-09-01）
 */
@Data
public class ShopStatusRequest {

    @NotNull(message = "status 不能为空")
    @Pattern(regexp = "[01]", message = "status 仅支持 0(停用)/1(启用)")
    private String status;
}
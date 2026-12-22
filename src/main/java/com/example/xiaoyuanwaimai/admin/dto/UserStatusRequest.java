package com.example.xiaoyuanwaimai.admin.dto;

import com.example.xiaoyuanwaimai.common.constant.StatusConstant;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 封禁/解封用户请求（接口设计文档 §4.13 PUT /api/admin/user/{id}/status，接口清单 61）
 * status：0=封禁 1=解封（FR-09-02）
 */
@Data
public class UserStatusRequest {

    @NotNull(message = "status 不能为空")
    @Pattern(regexp = "[01]", message = "status 仅支持 0(封禁)/1(解封)")
    private String status;
}
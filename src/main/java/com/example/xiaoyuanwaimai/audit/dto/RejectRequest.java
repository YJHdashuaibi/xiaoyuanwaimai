package com.example.xiaoyuanwaimai.audit.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 审核驳回请求（接口设计文档 §4.5，FR-02-03：驳回原因必填）
 */
@Data
public class RejectRequest {

    @NotBlank(message = "驳回原因不能为空")
    private String reason;
}
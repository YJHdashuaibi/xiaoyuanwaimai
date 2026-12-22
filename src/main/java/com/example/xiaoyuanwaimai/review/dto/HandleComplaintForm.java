package com.example.xiaoyuanwaimai.review.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 处理投诉表单（接口设计文档 §4.12 POST /api/admin/complaint/{id}/handle，FR-08-03）
 * action：NONE 仅记录结论 / WARN 责令整改 / OFF_SHELF 下架店铺（默认 NONE）
 */
@Data
public class HandleComplaintForm {

    /** 处理结果（≤500 字） */
    @NotBlank(message = "处理结果不能为空")
    @Size(max = 500, message = "处理结果不能超过500字")
    private String result;

    /** 处理动作：NONE/WARN/OFF_SHELF（可空，默认 NONE） */
    private String action;
}
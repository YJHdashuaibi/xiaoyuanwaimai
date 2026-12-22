package com.example.xiaoyuanwaimai.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 提交订单评价表单（接口设计文档 §4.12 POST /api/review，FR-08-01）
 */
@Data
public class SubmitReviewForm {

    /** 已完成订单 id */
    @NotNull(message = "订单 id 不能为空")
    private Long orderId;

    /** 1~5 星（1~5 整数） */
    @NotNull(message = "评分不能为空")
    @Min(value = 1, message = "评分须在 1~5 之间")
    @Max(value = 5, message = "评分须在 1~5 之间")
    private Integer rating;

    /** 文字评价，≤500 字 */
    @Size(max = 500, message = "文字评价不能超过500字")
    private String content;
}
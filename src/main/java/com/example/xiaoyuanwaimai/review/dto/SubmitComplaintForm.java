package com.example.xiaoyuanwaimai.review.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 提交投诉表单（接口设计文档 §4.12 POST /api/review/complaint，FR-08-02）
 * reasonType：FOOD_SAFETY/SERVICE/DELIVERY/PRICE/OTHER
 */
@Data
public class SubmitComplaintForm {

    /** 被投诉店铺 */
    @NotNull(message = "店铺 id 不能为空")
    private Long shopId;

    /** 关联订单（可选，对订单投诉时传） */
    private Long orderId;

    /** 原因类型 */
    @NotBlank(message = "投诉原因类型不能为空")
    private String reasonType;

    /** 投诉描述，≤500 字 */
    @NotBlank(message = "投诉描述不能为空")
    @Size(max = 500, message = "投诉描述不能超过500字")
    private String content;

    /** 截图 URL 数组 */
    private List<String> images;
}
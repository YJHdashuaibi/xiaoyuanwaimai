package com.example.xiaoyuanwaimai.review.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 处理投诉结果 VO（接口设计文档 §4.12 POST /api/admin/complaint/{id}/handle 响应）
 */
@Data
@Builder
public class ComplaintHandleVO {

    private String status;

    private String handleTime;
}
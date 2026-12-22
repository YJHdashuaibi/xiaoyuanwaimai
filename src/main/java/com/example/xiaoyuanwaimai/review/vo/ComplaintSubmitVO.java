package com.example.xiaoyuanwaimai.review.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 提交投诉结果 VO（接口设计文档 §4.12 POST /api/review/complaint 响应）
 */
@Data
@Builder
public class ComplaintSubmitVO {

    private Long id;

    private String complaintNo;

    private String status;
}
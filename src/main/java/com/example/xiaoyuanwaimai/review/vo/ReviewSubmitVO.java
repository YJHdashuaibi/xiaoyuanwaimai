package com.example.xiaoyuanwaimai.review.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 提交评价结果 VO（接口设计文档 §4.12 POST /api/review 响应）
 */
@Data
@Builder
public class ReviewSubmitVO {

    private Long id;

    private Long orderId;

    private Integer rating;

    private String content;

    /** yyyy-MM-dd HH:mm:ss */
    private String createTime;
}
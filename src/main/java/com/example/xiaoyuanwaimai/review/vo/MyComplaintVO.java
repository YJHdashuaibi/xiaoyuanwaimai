package com.example.xiaoyuanwaimai.review.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 我的投诉列表项 VO（接口设计文档 §4.12 GET /api/review/complaint/mine 响应，FR-08-04）
 */
@Data
@Builder
public class MyComplaintVO {

    private Long id;

    private String complaintNo;

    private Long shopId;

    private String shopName;

    private String reasonType;

    private String content;

    private String status;

    /** 处理结果描述（result） */
    private String handleResult;

    /** yyyy-MM-dd HH:mm:ss */
    private String handleTime;

    private String createTime;
}
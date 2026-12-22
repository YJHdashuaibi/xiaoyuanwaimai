package com.example.xiaoyuanwaimai.review.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 管理员投诉处理列表项 VO（接口设计文档 §4.12 GET /api/admin/complaint 响应）
 * 投诉人手机号脱敏（NFR-07）
 */
@Data
@Builder
public class AdminComplaintListVO {

    private Long id;

    private String complaintNo;

    private Long shopId;

    private String shopName;

    /** 投诉人手机号（脱敏） */
    private String userPhone;

    private String reasonType;

    private String content;

    /** 逗号分隔截图路径 → 数组 */
    private List<String> images;

    private String status;

    private String createTime;
}
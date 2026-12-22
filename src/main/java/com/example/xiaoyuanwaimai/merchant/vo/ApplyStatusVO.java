package com.example.xiaoyuanwaimai.merchant.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 入驻状态查询 VO（接口设计文档 §4.4 GET /api/merchant/apply/status 响应）
 */
@Data
@Builder
public class ApplyStatusVO {

    /** 最近一次申请 id */
    private Long latestApplyId;

    private String applyNo;

    /** PENDING/APPROVED/REJECTED */
    private String auditStatus;

    /** 驳回原因（REJECTED 时非空） */
    private String rejectReason;

    /** 是否已存在通过审核的店铺（GO-06） */
    private Boolean hasShop;
}
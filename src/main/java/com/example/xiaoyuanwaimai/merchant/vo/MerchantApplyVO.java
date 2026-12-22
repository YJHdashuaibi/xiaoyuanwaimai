package com.example.xiaoyuanwaimai.merchant.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 入驻申请提交结果 VO（接口设计文档 §4.4 POST /api/merchant/apply 响应）
 */
@Data
@Builder
public class MerchantApplyVO {

    private Long id;

    /** 申请编号 AP+日期+序号 */
    private String applyNo;

    /** PENDING */
    private String auditStatus;

    /** 提交时间 yyyy-MM-dd HH:mm:ss */
    private String submitTime;
}
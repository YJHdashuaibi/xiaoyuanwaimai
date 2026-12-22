package com.example.xiaoyuanwaimai.merchant.vo;

import com.example.xiaoyuanwaimai.audit.vo.AuditRecordVO;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 入驻申请详情 VO（接口设计文档 §4.4 GET /api/merchant/apply/{id} 响应）
 * 申请信息 + certList（资质图片地址数组）+ auditRecords（审核记录，若有）
 */
@Data
@Builder
public class ApplyDetailVO {

    private Long id;

    private String applyNo;

    private String shopName;

    private String shopAddress;

    private String shopCategory;

    private String contactName;

    private String contactPhone;

    private String description;

    private List<CertVO> certList;

    /** PENDING/APPROVED/REJECTED */
    private String auditStatus;

    private String rejectReason;

    /** 提交时间 yyyy-MM-dd HH:mm:ss */
    private String submitTime;

    /** 审核记录（按时间倒序） */
    private List<AuditRecordVO> auditRecords;
}
package com.example.xiaoyuanwaimai.audit.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 管理员入驻申请列表项 VO（接口设计文档 §4.5 GET /api/admin/audit/merchant-apply 响应项）
 */
@Data
@Builder
public class AdminApplyListVO {

    private Long id;

    private String applyNo;

    private String shopName;

    private String shopCategory;

    private String contactName;

    /** 脱敏手机号（NFR-07） */
    private String contactPhone;

    /** 提交时间 yyyy-MM-dd HH:mm:ss */
    private String submitTime;

    private String auditStatus;
}
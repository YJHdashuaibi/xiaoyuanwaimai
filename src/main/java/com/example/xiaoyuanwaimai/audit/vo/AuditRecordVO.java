package com.example.xiaoyuanwaimai.audit.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 审核记录 VO（接口设计文档 §4.5 GET /api/admin/audit/records 响应项）
 */
@Data
@Builder
public class AuditRecordVO {

    private Long id;

    /** SHOP_APPLY/SHOP_INFO */
    private String targetType;

    private Long targetId;

    /** APPROVE/REJECT */
    private String action;

    /** 审核管理员昵称（join user.nickname） */
    private String operatorName;

    private String remark;

    /** 审核时间 yyyy-MM-dd HH:mm:ss */
    private String auditTime;
}
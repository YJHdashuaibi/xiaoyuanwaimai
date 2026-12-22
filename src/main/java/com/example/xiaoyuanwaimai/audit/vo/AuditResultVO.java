package com.example.xiaoyuanwaimai.audit.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 审核操作结果 VO（接口设计文档 §4.5 approve/reject 响应）
 * 入驻通过：shopId + auditStatus；驳回/资质复核：auditStatus（+rejectReason）
 */
@Data
@Builder
public class AuditResultVO {

    /** 入驻通过后创建的店铺 id */
    private Long shopId;

    private String auditStatus;

    private String rejectReason;
}
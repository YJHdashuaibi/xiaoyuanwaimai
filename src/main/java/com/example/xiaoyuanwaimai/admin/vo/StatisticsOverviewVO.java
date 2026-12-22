package com.example.xiaoyuanwaimai.admin.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 平台运营总览 VO（接口设计文档 §4.13 GET /api/admin/statistics/overview，接口清单 65，FR-09-04）
 * 直接基于订单表/用户表/店铺表聚合（系统设计 §5.7，V1 不做独立数仓）；金额单位分（D-06）
 */
@Data
@Builder
public class StatisticsOverviewVO {

    /** 今日订单量 */
    private Long todayOrderCount;

    /** 今日交易额（分） */
    private Long todayAmount;

    /** 平台商家数（店铺数，含未审核/停用全量） */
    private Long shopCount;

    /** 平台用户数（全角色） */
    private Long userCount;

    /** 待审核数（入驻申请 PENDING + 资质变更 PENDING_REVIEW，FR-09-03） */
    private Long pendingAuditCount;

    /** 待处理投诉数（complaint.status=PENDING，FR-09-04） */
    private Long pendingComplaintCount;
}
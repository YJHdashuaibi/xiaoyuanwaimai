package com.example.xiaoyuanwaimai.audit.service;

import com.example.xiaoyuanwaimai.audit.vo.AdminApplyDetailVO;
import com.example.xiaoyuanwaimai.audit.vo.AdminApplyListVO;
import com.example.xiaoyuanwaimai.audit.vo.AuditRecordVO;
import com.example.xiaoyuanwaimai.audit.vo.AuditResultVO;
import com.example.xiaoyuanwaimai.audit.vo.ShopReviewVO;
import com.example.xiaoyuanwaimai.common.result.PageResult;

/**
 * 管理员审核服务（M02，接口清单 14~21 号）
 */
public interface AuditService {

    /** 待审核入驻申请列表（默认 PENDING，可筛选） */
    PageResult<AdminApplyListVO> pageMerchantApply(String auditStatus, int page, int size);

    /** 入驻申请详情（含资质与商家账号信息，管理员可见完整手机号） */
    AdminApplyDetailVO getApplyDetail(Long applyId);

    /** 审核通过入驻（单事务）：创建 shop → audit_status=APPROVED → 写审核记录（GO-06） */
    AuditResultVO approveApply(Long applyId, Long operatorId);

    /** 审核驳回入驻（FR-02-03 原因必填） */
    AuditResultVO rejectApply(Long applyId, Long operatorId, String reason);

    /** 资质变更待复核列表（默认 PENDING_REVIEW，可筛选） */
    PageResult<ShopReviewVO> pageShopReview(String auditStatus, int page, int size);

    /** 资质变更审核通过：pending 提升为生效资质（FR-02-05） */
    AuditResultVO approveShop(Long shopId, Long operatorId);

    /** 资质变更审核驳回：清空 pending 回滚 APPROVED */
    AuditResultVO rejectShop(Long shopId, Long operatorId, String reason);

    /** 审核记录查询（targetType/targetId 可选筛选，倒序） */
    PageResult<AuditRecordVO> pageRecords(String targetType, Long targetId, int page, int size);
}
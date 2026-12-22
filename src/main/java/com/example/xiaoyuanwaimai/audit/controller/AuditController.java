package com.example.xiaoyuanwaimai.audit.controller;

import com.example.xiaoyuanwaimai.audit.dto.RejectRequest;
import com.example.xiaoyuanwaimai.audit.service.AuditService;
import com.example.xiaoyuanwaimai.audit.vo.AdminApplyDetailVO;
import com.example.xiaoyuanwaimai.audit.vo.AdminApplyListVO;
import com.example.xiaoyuanwaimai.audit.vo.AuditRecordVO;
import com.example.xiaoyuanwaimai.audit.vo.AuditResultVO;
import com.example.xiaoyuanwaimai.audit.vo.ShopReviewVO;
import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.security.annotation.RequireRole;
import com.example.xiaoyuanwaimai.security.context.LoginUser;
import com.example.xiaoyuanwaimai.security.context.LoginUserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员审核接口（M02，接口清单 14~21 号，管理员）
 * 身份一律取自 LoginUserContext（D-05）
 */
@RestController
@RequestMapping("/api/admin/audit")
@RequiredArgsConstructor
@RequireRole(RoleConstant.ADMIN)
public class AuditController {

    private final AuditService auditService;

    /** 待审核入驻申请列表（接口清单 14） */
    @GetMapping("/merchant-apply")
    public Result<PageResult<AdminApplyListVO>> merchantApplyPage(
            @RequestParam(value = "auditStatus", required = false) String auditStatus,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        return Result.success(auditService.pageMerchantApply(auditStatus, page, size));
    }

    /** 入驻申请详情（接口清单 15） */
    @GetMapping("/merchant-apply/{id}")
    public Result<AdminApplyDetailVO> merchantApplyDetail(@PathVariable("id") Long id) {
        return Result.success(auditService.getApplyDetail(id));
    }

    /** 审核通过入驻（接口清单 16） */
    @PostMapping("/merchant-apply/{id}/approve")
    public Result<AuditResultVO> approveApply(@PathVariable("id") Long id) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(auditService.approveApply(id, loginUser.getUserId()));
    }

    /** 审核驳回入驻（接口清单 17，FR-02-03 原因必填） */
    @PostMapping("/merchant-apply/{id}/reject")
    public Result<AuditResultVO> rejectApply(@PathVariable("id") Long id,
                                             @Valid @RequestBody RejectRequest request) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(auditService.rejectApply(id, loginUser.getUserId(), request.getReason()));
    }

    /** 资质变更待复核列表（接口清单 18） */
    @GetMapping("/shop")
    public Result<PageResult<ShopReviewVO>> shopReviewPage(
            @RequestParam(value = "auditStatus", required = false) String auditStatus,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        return Result.success(auditService.pageShopReview(auditStatus, page, size));
    }

    /** 资质变更审核通过（接口清单 19，FR-02-05） */
    @PostMapping("/shop/{id}/approve")
    public Result<AuditResultVO> approveShop(@PathVariable("id") Long id) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(auditService.approveShop(id, loginUser.getUserId()));
    }

    /** 资质变更审核驳回（接口清单 20，FR-02-05） */
    @PostMapping("/shop/{id}/reject")
    public Result<AuditResultVO> rejectShop(@PathVariable("id") Long id,
                                            @Valid @RequestBody RejectRequest request) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(auditService.rejectShop(id, loginUser.getUserId(), request.getReason()));
    }

    /** 审核记录查询（接口清单 21） */
    @GetMapping("/records")
    public Result<PageResult<AuditRecordVO>> records(
            @RequestParam(value = "targetType", required = false) String targetType,
            @RequestParam(value = "targetId", required = false) Long targetId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        return Result.success(auditService.pageRecords(targetType, targetId, page, size));
    }
}
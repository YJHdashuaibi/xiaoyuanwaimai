package com.example.xiaoyuanwaimai.review.controller;

import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.review.dto.HandleComplaintForm;
import com.example.xiaoyuanwaimai.review.service.ComplaintService;
import com.example.xiaoyuanwaimai.review.vo.AdminComplaintListVO;
import com.example.xiaoyuanwaimai.review.vo.ComplaintHandleVO;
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
 * 管理员投诉处理接口（M08/M09，接口清单 58/59，FR-08-03）
 * 默认返回 PENDING 未处理队列；OFF_SHELF 联动下架店铺（接口设计文档 §4.12）
 */
@RestController
@RequestMapping("/api/admin/complaint")
@RequiredArgsConstructor
@RequireRole(RoleConstant.ADMIN)
public class AdminComplaintController {

    private final ComplaintService complaintService;

    /** 投诉处理列表（接口清单 58，默认 PENDING 未处理队列） */
    @GetMapping
    public Result<PageResult<AdminComplaintListVO>> complaintPage(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        return Result.success(complaintService.pageAdmin(status, page, size));
    }

    /** 处理投诉（接口清单 59，重复处理 1702） */
    @PostMapping("/{id}/handle")
    public Result<ComplaintHandleVO> handleComplaint(@PathVariable("id") Long complaintId,
                                                     @Valid @RequestBody HandleComplaintForm form) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(complaintService.handle(loginUser.getUserId(), complaintId, form));
    }
}
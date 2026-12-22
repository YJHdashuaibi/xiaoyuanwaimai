package com.example.xiaoyuanwaimai.merchant.controller;

import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.merchant.dto.MerchantApplyForm;
import com.example.xiaoyuanwaimai.merchant.service.MerchantApplyService;
import com.example.xiaoyuanwaimai.merchant.vo.ApplyDetailVO;
import com.example.xiaoyuanwaimai.merchant.vo.ApplyStatusVO;
import com.example.xiaoyuanwaimai.merchant.vo.MerchantApplyVO;
import com.example.xiaoyuanwaimai.security.annotation.RequireRole;
import com.example.xiaoyuanwaimai.security.context.LoginUser;
import com.example.xiaoyuanwaimai.security.context.LoginUserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 商家入驻接口（M02，接口清单 11~13 号，商家）
 * 身份一律取自 LoginUserContext，禁止信任前端 userId（AC-10）
 */
@RestController
@RequestMapping("/api/merchant/apply")
@RequiredArgsConstructor
@RequireRole(RoleConstant.MERCHANT)
public class MerchantApplyController {

    private final MerchantApplyService applyService;

    /** 提交入驻申请（接口清单 11）：multipart 表单 + certTypes + 资质文件数组 */
    @PostMapping
    public Result<MerchantApplyVO> apply(@Valid @ModelAttribute MerchantApplyForm request,
                                         @RequestParam(value = "certTypes") List<String> certTypes,
                                         @RequestParam(value = "certFiles") List<MultipartFile> certFiles) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(applyService.apply(loginUser.getUserId(), request, certTypes, certFiles));
    }

    /** 查询我的入驻状态（接口清单 12） */
    @GetMapping("/status")
    public Result<ApplyStatusVO> status() {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(applyService.getStatus(loginUser.getUserId()));
    }

    /** 入驻申请详情（接口清单 13） */
    @GetMapping("/{id}")
    public Result<ApplyDetailVO> detail(@PathVariable("id") Long id) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(applyService.getDetail(loginUser.getUserId(), id));
    }
}
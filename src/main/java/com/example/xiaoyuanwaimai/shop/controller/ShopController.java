package com.example.xiaoyuanwaimai.shop.controller;

import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.security.annotation.RequireRole;
import com.example.xiaoyuanwaimai.security.context.LoginUser;
import com.example.xiaoyuanwaimai.security.context.LoginUserContext;
import com.example.xiaoyuanwaimai.shop.dto.BusinessStatusRequest;
import com.example.xiaoyuanwaimai.shop.dto.ShopUpdateForm;
import com.example.xiaoyuanwaimai.shop.service.ShopService;
import com.example.xiaoyuanwaimai.shop.vo.ShopBusinessVO;
import com.example.xiaoyuanwaimai.shop.vo.ShopCertVO;
import com.example.xiaoyuanwaimai.shop.vo.ShopVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 商家店铺接口（M03，接口清单 22~25，商家）
 * 身份一律取自 LoginUserContext，禁止信任前端 userId（AC-10）
 */
@RestController
@RequestMapping("/api/merchant/shop")
@RequiredArgsConstructor
@RequireRole(RoleConstant.MERCHANT)
public class ShopController {

    private final ShopService shopService;

    /** 获取我的店铺（接口清单 22）：未入驻成功返回 data:null */
    @GetMapping
    public Result<ShopVO> myShop() {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(shopService.getMyShop(loginUser.getUserId()));
    }

    /** 修改店铺基础信息（接口清单 23）：不传字段保持原值 */
    @PutMapping
    public Result<Void> updateInfo(@Valid @RequestBody ShopUpdateForm request) {
        LoginUser loginUser = LoginUserContext.require();
        shopService.updateInfo(loginUser.getUserId(), request);
        return Result.success(null);
    }

    /** 切换营业状态（接口清单 24，FR-03-02） */
    @PutMapping("/business-status")
    public Result<ShopBusinessVO> switchBusinessStatus(@Valid @RequestBody BusinessStatusRequest request) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(shopService.switchBusinessStatus(loginUser.getUserId(), request));
    }

    /** 提交资质变更（重新审核，接口清单 25，FR-02-05） */
    @PostMapping("/cert")
    public Result<ShopCertVO> submitCert(@RequestParam("certTypes") List<String> certTypes,
                                         @RequestParam("certFiles") List<MultipartFile> certFiles,
                                         @RequestParam(value = "remark", required = false) String remark,
                                         @RequestParam(value = "attachFiles", required = false) List<MultipartFile> attachFiles) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(shopService.submitCert(loginUser.getUserId(), certTypes, certFiles, remark, attachFiles));
    }
}
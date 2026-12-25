package com.example.xiaoyuanwaimai.coupon.controller;

import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.coupon.dto.CouponForm;
import com.example.xiaoyuanwaimai.coupon.service.CouponService;
import com.example.xiaoyuanwaimai.coupon.vo.CouponVO;
import com.example.xiaoyuanwaimai.security.annotation.RequireRole;
import com.example.xiaoyuanwaimai.security.context.LoginUser;
import com.example.xiaoyuanwaimai.security.context.LoginUserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商家优惠券管理接口（B-05，商家）
 * 身份一律取自 LoginUserContext，禁止信任前端 shopId（AC-10）
 */
@RestController
@RequestMapping("/api/merchant/coupon")
@RequiredArgsConstructor
@RequireRole(RoleConstant.MERCHANT)
public class MerchantCouponController {

    private final CouponService couponService;

    /** 发布满减优惠券（金额单位：分） */
    @PostMapping
    public Result<CouponVO> create(@Valid @RequestBody CouponForm form) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(couponService.createCoupon(loginUser.getUserId(), form));
    }

    /** 本店优惠券列表 */
    @GetMapping
    public Result<List<CouponVO>> list() {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(couponService.listMyCoupons(loginUser.getUserId()));
    }

    /** 停用/启用券：status 1=生效 0=停用 */
    @PutMapping("/{id}/status")
    public Result<CouponVO> switchStatus(@PathVariable("id") Long id,
                                         @RequestParam Integer status) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(couponService.switchStatus(loginUser.getUserId(), id, status));
    }

    /** 删除券（逻辑删除） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        LoginUser loginUser = LoginUserContext.require();
        couponService.deleteCoupon(loginUser.getUserId(), id);
        return Result.success(null);
    }
}
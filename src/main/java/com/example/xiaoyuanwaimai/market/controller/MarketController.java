package com.example.xiaoyuanwaimai.market.controller;

import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.coupon.service.CouponService;
import com.example.xiaoyuanwaimai.coupon.vo.CouponVO;
import com.example.xiaoyuanwaimai.market.service.MarketService;
import com.example.xiaoyuanwaimai.market.vo.DishSearchItemVO;
import com.example.xiaoyuanwaimai.market.vo.ShopDetailVO;
import com.example.xiaoyuanwaimai.market.vo.ShopListItemVO;
import com.example.xiaoyuanwaimai.market.vo.ShopMenuVO;
import com.example.xiaoyuanwaimai.security.annotation.RequireLogin;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 浏览检索接口（M05，接口清单 34~37，面向登录用户只读）
 * 角色边界：/api/market/** 允许学生/商家/管理员登录后浏览（系统设计文档 §4.3）
 * 过滤规则（服务端统一）：仅返回审核通过+启用+营业中+当前营业时段的店铺（GO-06/FR-05-01）
 */
@RestController
@RequestMapping("/api/market")
@RequiredArgsConstructor
@RequireLogin
public class MarketController {

    private final MarketService marketService;
    private final CouponService couponService;

    /** 34 商家列表：关键词/分类/区域/排序 + 分页 */
    @GetMapping("/shop")
    public Result<PageResult<ShopListItemVO>> pageShops(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String zone,
            @RequestParam(required = false, defaultValue = "default") String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(marketService.pageShops(keyword, category, zone, sort, page, size));
    }

    /** 35 商家详情（资质审核通过才展示，FR-05-05） */
    @GetMapping("/shop/{id}")
    public Result<ShopDetailVO> shopDetail(@PathVariable Long id) {
        return Result.success(marketService.getShopDetail(id));
    }

    /** 36 商家菜单（含菜品，仅上架菜品） */
    @GetMapping("/shop/{id}/menu")
    public Result<ShopMenuVO> shopMenu(@PathVariable Long id) {
        return Result.success(marketService.getShopMenu(id));
    }

    /** 商家优惠券列表（B-05）：仅返回生效中且在活动期内的满减券 */
    @GetMapping("/shop/{id}/coupons")
    public Result<List<CouponVO>> shopCoupons(@PathVariable Long id) {
        return Result.success(couponService.listActiveByShopId(id));
    }

    /** 37 菜品搜索（关键词必填，仅营业中店铺的在架菜品） */
    @GetMapping("/dish")
    public Result<PageResult<DishSearchItemVO>> searchDish(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(marketService.searchDishes(keyword, page, size));
    }
}
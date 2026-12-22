package com.example.xiaoyuanwaimai.admin.controller;

import com.example.xiaoyuanwaimai.admin.dto.ShopStatusRequest;
import com.example.xiaoyuanwaimai.admin.dto.UserStatusRequest;
import com.example.xiaoyuanwaimai.admin.service.AdminService;
import com.example.xiaoyuanwaimai.admin.vo.AdminOrderListVO;
import com.example.xiaoyuanwaimai.admin.vo.AdminShopListVO;
import com.example.xiaoyuanwaimai.admin.vo.AdminUserListVO;
import com.example.xiaoyuanwaimai.admin.vo.StatisticsOverviewVO;
import com.example.xiaoyuanwaimai.admin.vo.StatusChangeVO;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台管理接口（M09，接口清单 60~65，FR-09-01~04）
 * 用户/商家监管、订单监管与平台运营总览；身份一律取自 LoginUserContext（D-05）
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@RequireRole(RoleConstant.ADMIN)
public class AdminController {

    private final AdminService adminService;

    /** 用户管理列表（接口清单 60，手机号脱敏） */
    @GetMapping("/user")
    public Result<PageResult<AdminUserListVO>> userPage(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "role", required = false) String role,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        return Result.success(adminService.pageUsers(keyword, role, status, page, size));
    }

    /** 封禁/解封用户（接口清单 61，FR-09-02，写操作日志 NFR-08） */
    @PutMapping("/user/{id}/status")
    public Result<StatusChangeVO> userStatus(@PathVariable("id") Long id,
                                             @Valid @RequestBody UserStatusRequest request) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(adminService.changeUserStatus(loginUser.getUserId(), id,
                Integer.parseInt(request.getStatus())));
    }

    /** 商家管理列表（接口清单 62，经营者手机号脱敏） */
    @GetMapping("/shop")
    public Result<PageResult<AdminShopListVO>> shopPage(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "auditStatus", required = false) String auditStatus,
            @RequestParam(value = "businessStatus", required = false) Integer businessStatus,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        return Result.success(adminService.pageShops(keyword, auditStatus, businessStatus, status, page, size));
    }

    /** 启用/停用店铺（接口清单 63，FR-09-01，写操作日志 NFR-08） */
    @PutMapping("/shop/{id}/status")
    public Result<StatusChangeVO> shopStatus(@PathVariable("id") Long id,
                                             @Valid @RequestBody ShopStatusRequest request) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(adminService.changeShopStatus(loginUser.getUserId(), id,
                Integer.parseInt(request.getStatus())));
    }

    /** 订单监管查询（接口清单 64，FR-09-04 只读全量） */
    @GetMapping("/order")
    public Result<PageResult<AdminOrderListVO>> orderPage(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "shopId", required = false) Long shopId,
            @RequestParam(value = "date", required = false) String date,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        return Result.success(adminService.pageOrders(keyword, status, shopId, date, page, size));
    }

    /** 平台运营总览（接口清单 65，FR-09-04） */
    @GetMapping("/statistics/overview")
    public Result<StatisticsOverviewVO> overview() {
        return Result.success(adminService.overview());
    }
}
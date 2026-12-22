package com.example.xiaoyuanwaimai.admin.service;

import com.example.xiaoyuanwaimai.admin.vo.AdminOrderListVO;
import com.example.xiaoyuanwaimai.admin.vo.AdminShopListVO;
import com.example.xiaoyuanwaimai.admin.vo.AdminUserListVO;
import com.example.xiaoyuanwaimai.admin.vo.StatisticsOverviewVO;
import com.example.xiaoyuanwaimai.admin.vo.StatusChangeVO;
import com.example.xiaoyuanwaimai.common.result.PageResult;

/**
 * 后台管理服务接口（M09，接口清单 60~65，FR-09-01~04）
 */
public interface AdminService {

    /** 用户管理列表（接口 60） */
    PageResult<AdminUserListVO> pageUsers(String keyword, String role, Integer status, int page, int size);

    /** 封禁/解封用户（接口 61） */
    StatusChangeVO changeUserStatus(Long operatorId, Long userId, Integer status);

    /** 商家管理列表（接口 62） */
    PageResult<AdminShopListVO> pageShops(String keyword, String auditStatus, Integer businessStatus,
                                          Integer status, int page, int size);

    /** 启用/停用店铺（接口 63） */
    StatusChangeVO changeShopStatus(Long operatorId, Long shopId, Integer status);

    /** 订单监管查询（接口 64） */
    PageResult<AdminOrderListVO> pageOrders(String keyword, String status, Long shopId,
                                            String date, int page, int size);

    /** 平台运营总览（接口 65） */
    StatisticsOverviewVO overview();
}
package com.example.xiaoyuanwaimai.market.service;

import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.market.vo.DishSearchItemVO;
import com.example.xiaoyuanwaimai.market.vo.ShopDetailVO;
import com.example.xiaoyuanwaimai.market.vo.ShopListItemVO;
import com.example.xiaoyuanwaimai.market.vo.ShopMenuVO;

/**
 * 浏览检索服务（M05，接口清单 34~37）
 * 只读聚合查询；所有接口统一按"审核通过+启用+营业中+当前营业时段"过滤（GO-06/FR-05-01）
 */
public interface MarketService {

    /** 34 商家列表（学生端）：关键词/分类/区域/排序 + 分页 */
    PageResult<ShopListItemVO> pageShops(String keyword, String category, String zone, String sort, int page, int size);

    /** 35 商家详情：资质字段仅在审核通过时返回（FR-05-05） */
    ShopDetailVO getShopDetail(Long shopId);

    /** 36 商家菜单（含菜品）：仅返回上架菜品（FR-05-04） */
    ShopMenuVO getShopMenu(Long shopId);

    /** 37 菜品搜索：仅返回营业中店铺的在架菜品（FR-05-02） */
    PageResult<DishSearchItemVO> searchDishes(String keyword, int page, int size);
}
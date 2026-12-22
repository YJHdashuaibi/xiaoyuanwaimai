package com.example.xiaoyuanwaimai.market.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 商家菜单 VO（接口设计文档 §4.8 GET /api/market/shop/{id}/menu 响应，接口清单 36）
 * 按分类聚合返回上架菜品（FR-05-04）
 */
@Data
@Builder
public class ShopMenuVO {

    /** 店铺 id */
    private Long shopId;

    /** 店铺名称 */
    private String shopName;

    /** 分类列表（含菜品） */
    private List<CategoryDishesVO> categories;
}
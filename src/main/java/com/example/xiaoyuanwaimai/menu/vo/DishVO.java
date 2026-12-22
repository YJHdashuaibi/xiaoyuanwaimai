package com.example.xiaoyuanwaimai.menu.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 菜品 VO（接口设计文档 §4.7 GET /api/merchant/menu/dish 响应、POST/PUT/上下架）
 * 字段与接口文档响应示例一一对应：id/categoryId/name/image/price/description/tag/status/stock/monthSales
 */
@Data
@Builder
public class DishVO {

    private Long id;

    private Long categoryId;

    private String name;

    private String image;

    private Long price;

    private String description;

    private String tag;

    /** 1=上架 0=下架 */
    private Integer status;

    /** 可售库存（NULL=不限） */
    private Integer stock;

    /** 月售（冗余聚合） */
    private Integer monthSales;
}
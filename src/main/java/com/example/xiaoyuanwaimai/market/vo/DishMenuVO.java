package com.example.xiaoyuanwaimai.market.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 菜单内菜品 VO（接口设计文档 §4.8 商家菜单响应 dishes 项）
 * stockStatus：1=可售 0=售罄/限售（stock=0）；仅返回上架菜品（FR-05-04）
 */
@Data
@Builder
public class DishMenuVO {

    private Long id;

    private String name;

    private String image;

    /** 单价（分） */
    private Long price;

    /** 口味标签（如"微辣/不辣"） */
    private String tag;

    /** 月售 */
    private Integer monthSales;

    /** 1=可售 0=售罄 */
    private Integer stockStatus;
}
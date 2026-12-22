package com.example.xiaoyuanwaimai.market.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 菜品搜索结果项 VO（接口设计文档 §4.8 GET /api/market/dish 响应，接口清单 37，FR-05-02）
 * 搜索命中菜品时附带店铺信息（FR-05-04）
 */
@Data
@Builder
public class DishSearchItemVO {

    private Long id;

    private String name;

    private String image;

    /** 单价（分） */
    private Long price;

    /** 口味标签 */
    private String tag;

    /** 月售 */
    private Integer monthSales;

    /** 所属店铺 id */
    private Long shopId;

    /** 店铺名称 */
    private String shopName;

    /** 店铺招牌图 */
    private String shopLogo;
}
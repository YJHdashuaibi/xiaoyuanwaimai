package com.example.xiaoyuanwaimai.market.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 店铺招牌菜 VO（配合 ShopListItemVO.featuredDishes 使用，FR-05-01 卡面展示售卖内容）
 * 按月售降序取 top3 的上架菜品，供学生端首页卡面展示"这家店在卖什么"。
 */
@Data
@Builder
public class FeaturedDishVO {

    private Long id;

    /** 菜品名称 */
    private String name;

    /** 菜品图片 URL（可能为空） */
    private String image;

    /** 单价（分） */
    private Long price;

    /** 月售 */
    private Integer monthSales;
}
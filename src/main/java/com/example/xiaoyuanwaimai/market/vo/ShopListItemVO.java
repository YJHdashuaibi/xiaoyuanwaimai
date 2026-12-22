package com.example.xiaoyuanwaimai.market.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商家列表项 VO（接口设计文档 §4.8 GET /api/market/shop 响应，接口清单 34）
 * 卡片字段：名称/评分/月售/起送价/配送费/预计送达时间（FR-05-01）
 */
@Data
@Builder
public class ShopListItemVO {

    private Long id;

    private String name;

    private String logo;

    /** 分类枚举：FAST_FOOD/DRINK/MEAL/FRUIT/OTHER */
    private String category;

    /** 配送商圈枚举：SCHOOL_TOWN/SOUTH_GATE/NORTH_GATE（学生端定位展示与筛选） */
    private String zone;

    /** 起送价（分） */
    private Long minPrice;

    /** 配送费（分） */
    private Long deliveryFee;

    /** 平均评分 */
    private BigDecimal overallRating;

    /** 月售 */
    private Integer monthSales;

    /** 预计送达时长（分钟） */
    private Integer estimatedDeliveryMin;

    /** 店铺公告（FR-05-05，供学生端首页卡片展示） */
    private String notices;

    /** 招牌菜 top3（按月售降序，供卡面展示售卖内容，FR-05-01） */
    private List<FeaturedDishVO> featuredDishes;

    /** 每日开店时间 HH:mm:ss（可空=全天） */
    private String openTime;

    /** 每日关店时间 HH:mm:ss */
    private String closeTime;
}
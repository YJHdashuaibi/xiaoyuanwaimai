package com.example.xiaoyuanwaimai.market.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 商家详情 VO（接口设计文档 §4.8 GET /api/market/shop/{id} 响应，接口清单 35）
 * 资质展示规则（FR-02-05/FR-05-05）：licenseUrl/foodCertUrl 仅在 auditStatus=APPROVED 时对外展示
 */
@Data
@Builder
public class ShopDetailVO {

    private Long id;

    private String name;

    private String logo;

    /** 分类枚举：FAST_FOOD/DRINK/MEAL/FRUIT/OTHER */
    private String category;

    private String address;

    /** 商家联系电话（NFR-07 脱敏：138****3333） */
    private String contactPhone;

    private String description;

    /** 店铺公告（FR-05-05） */
    private String notices;

    /** 起送价（分） */
    private Long minPrice;

    /** 配送费（分） */
    private Long deliveryFee;

    /** 配送范围说明 */
    private String deliveryRange;

    /** 平均评分 */
    private BigDecimal overallRating;

    /** 月售 */
    private Integer monthSales;

    /** 预计送达时长（分钟） */
    private Integer estimatedDeliveryMin;

    /** 营业执照 URL（仅在审核通过时展示） */
    private String licenseUrl;

    /** 食品经营许可证 URL（仅在审核通过时展示） */
    private String foodCertUrl;

    /** 营业开关：1=营业中 0=休息中 */
    private Integer businessStatus;

    /** 每日开店时间 HH:mm:ss（可空=全天） */
    private String openTime;

    /** 每日关店时间 HH:mm:ss */
    private String closeTime;
}
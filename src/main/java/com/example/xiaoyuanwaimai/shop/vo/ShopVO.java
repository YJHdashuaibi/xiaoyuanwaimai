package com.example.xiaoyuanwaimai.shop.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 我的店铺详情 VO（接口设计文档 §4.6 GET /api/merchant/shop 响应，接口清单 22）
 * 时间字段 openTime/closeTime 按接口文档约定输出 HH:mm:ss
 */
@Data
@Builder
public class ShopVO {

    private Long id;

    private String name;

    private String logo;

    /** 分类枚举：FAST_FOOD/DRINK/MEAL/FRUIT/OTHER */
    private String category;

    /** 配送商圈枚举：SCHOOL_TOWN/SOUTH_GATE/NORTH_GATE（学生端定位配送区域） */
    private String zone;

    private String address;

    private String contactPhone;

    private String description;

    /** 起送价（分） */
    private Long minPrice;

    /** 配送费（分） */
    private Long deliveryFee;

    private String deliveryRange;

    private String notices;

    /** 预计送达时长（分钟） */
    private Integer estimatedDeliveryMin;

    /** 营业开关：1=营业中 0=休息中（FR-03-02） */
    private Integer businessStatus;

    /** PENDING/APPROVED/REJECTED/PENDING_REVIEW（D-11） */
    private String auditStatus;

    /** 平台管控：1=启用 0=停用（FR-09-01） */
    private Integer status;

    /** 每日开店时间 HH:mm:ss（可空=全天） */
    private String openTime;

    /** 每日关店时间 HH:mm:ss */
    private String closeTime;
}
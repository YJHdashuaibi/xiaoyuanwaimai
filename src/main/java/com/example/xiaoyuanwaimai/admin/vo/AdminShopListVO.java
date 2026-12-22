package com.example.xiaoyuanwaimai.admin.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 商家管理列表项 VO（接口设计文档 §4.13 GET /api/admin/shop 响应项，接口清单 62）
 * ownerPhone 为经营者账号手机号（脱敏，NFR-07）；管理员可查看全量店铺（含未审核/停用，GO-06/M09）
 */
@Data
@Builder
public class AdminShopListVO {

    private Long id;

    private String name;

    /** 经营者账号手机号（脱敏） */
    private String ownerPhone;

    /** 店铺分类：FAST_FOOD/DRINK/MEAL/FRUIT/OTHER */
    private String category;

    /** 起送价（分） */
    private Long minPrice;

    /** 配送费（分） */
    private Long deliveryFee;

    /** PENDING/APPROVED/REJECTED/PENDING_REVIEW */
    private String auditStatus;

    /** 营业开关：1=营业中 0=休息中 */
    private Integer businessStatus;

    /** 平台管控：1=启用 0=停用（FR-09-01） */
    private Integer status;

    /** 月售聚合（冗余） */
    private Integer monthSales;

    /** 平均评分 */
    private BigDecimal overallRating;

    /** 注册时间 yyyy-MM-dd HH:mm:ss */
    private String createTime;
}
package com.example.xiaoyuanwaimai.shop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 店铺（商户主体）实体（数据库设计文档 §5.6 shop 表，M03 核心审核对象）
 * D-11：auditStatus 决定能否暴露与接单；businessStatus 由商家控制营业开关
 */
@Data
@TableName("shop")
public class Shop {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 经营者账号 → user.id，一个商家一张店（D-04，uk_shop_merchant_user） */
    private Long merchantUserId;

    /** 店铺名称 */
    private String name;

    /** 店铺招牌图 */
    private String logo;

    /** 店铺简介 */
    private String description;

    /** 店铺分类枚举：FAST_FOOD/DRINK/MEAL/FRUIT/OTHER */
    private String category;

    /** 配送商圈枚举：SCHOOL_TOWN/SOUTH_GATE/NORTH_GATE（学生端定位切换配送区域，按商圈过滤店铺） */
    private String zone;

    /** 营业地址 */
    private String address;

    /** 店铺联系电话 */
    private String contactPhone;

    /** 起送价（分） */
    private Long minPrice;

    /** 配送费（分） */
    private Long deliveryFee;

    /** 配送范围说明 */
    private String deliveryRange;

    /** 店铺公告（FR-05-05） */
    private String notices;

    /** 预计送达时长（分钟） */
    private Integer estimatedDeliveryMin;

    /** 当前生效营业执照 URL（仅 APPROVED 时对外展示，FR-05-05） */
    private String licenseUrl;

    /** 当前生效食品经营许可证 URL */
    private String foodCertUrl;

    /** 待复核新营业执照 URL（资质变更暂存，FR-02-05） */
    private String pendingLicenseUrl;

    /** 待复核新许可证 URL */
    private String pendingFoodCertUrl;

    /** 资质变更说明文字 */
    private String pendingRemark;

    /** 资质变更附件文件 JSON 数组：[{"name":"xx.pdf","url":"/uploads/..."}] */
    private String pendingAttach;

    /** 营业开关：1=营业中 0=休息中（FR-03-02，商家可改） */
    private Integer businessStatus;

    /** PENDING/APPROVED/REJECTED/PENDING_REVIEW（D-11，GO-06） */
    private String auditStatus;

    /** 每日开始营业时间（可空=全天） */
    private LocalTime openTime;

    /** 每日停止营业时间 */
    private LocalTime closeTime;

    /** 月售聚合（冗余） */
    private Integer monthSales;

    /** 平均评分（冗余聚合） */
    private BigDecimal overallRating;

    /** 平台管控：1=启用 0=停用（FR-09-01） */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
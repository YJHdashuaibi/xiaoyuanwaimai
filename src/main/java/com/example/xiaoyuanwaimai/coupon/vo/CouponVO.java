package com.example.xiaoyuanwaimai.coupon.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 优惠券展示 VO（商家端管理列表 + 学生端商家详情共用）
 * 金额字段单位：分（前端 fenToYuanNum 展示）
 */
@Data
@Builder
public class CouponVO {

    private Long id;

    private Long shopId;

    /** 店铺名称（会员中心跨店展示用，非会员专享券列表时可不填） */
    private String shopName;

    private String name;

    /** 使用门槛（分） */
    private Long threshold;

    /** 优惠金额（分） */
    private Long discount;

    /** 1=生效中 0=已停用 */
    private Integer status;

    /** 1=仅会员可用（会员专享券，B-10） 0=普通券 */
    private Integer memberOnly;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private LocalDateTime createTime;
}
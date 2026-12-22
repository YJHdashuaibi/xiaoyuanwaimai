package com.example.xiaoyuanwaimai.shop.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改店铺基础信息表单（接口设计文档 §4.6 PUT /api/merchant/shop，接口清单 23）
 * 全部字段可空：不传保持原值；资质字段（营业执照等）变更走 cert 接口重新审核（FR-02-05）
 */
@Data
public class ShopUpdateForm {

    @Size(max = 50, message = "店铺名称不能超过50字")
    private String name;

    @Size(max = 255, message = "LOGO 地址不合法")
    private String logo;

    /** 分类枚举：FAST_FOOD/DRINK/MEAL/FRUIT/OTHER（由服务层校验合法性） */
    @Size(max = 30, message = "店铺分类枚举非法")
    private String category;

    /** 配送商圈枚举：SCHOOL_TOWN/SOUTH_GATE/NORTH_GATE（由服务层校验合法性） */
    @Size(max = 30, message = "配送商圈枚举非法")
    private String zone;

    @Size(max = 200, message = "营业地址不能超过200字")
    private String address;

    @Size(max = 20, message = "联系电话格式非法")
    private String contactPhone;

    @Size(max = 500, message = "店铺简介不能超过500字")
    private String description;

    /** 起送价（分） */
    @Min(value = 0, message = "起送价不能为负数")
    private Long minPrice;

    /** 配送费（分） */
    @Min(value = 0, message = "配送费不能为负数")
    private Long deliveryFee;

    @Size(max = 200, message = "配送范围说明不能超过200字")
    private String deliveryRange;

    @Size(max = 200, message = "店铺公告不能超过200字")
    private String notices;

    /** 预计送达时长（分钟，默认 30） */
    @Min(value = 1, message = "预计送达时长必须大于0")
    @Max(value = 120, message = "预计送达时长不能超过120分钟")
    private Integer estimatedDeliveryMin;

    /** 每天开店时间 HH:mm:ss */
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d:[0-5]\\d$", message = "开店时间格式必须为 HH:mm:ss")
    private String openTime;

    /** 每天关店时间 HH:mm:ss */
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d:[0-5]\\d$", message = "关店时间格式必须为 HH:mm:ss")
    private String closeTime;
}
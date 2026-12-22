package com.example.xiaoyuanwaimai.shop.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 切换营业状态结果 VO（接口设计文档 §4.6 PUT /api/merchant/shop/business-status 响应，接口清单 24）
 */
@Data
@Builder
public class ShopBusinessVO {

    /** 切换后的营业状态：1=营业中 0=休息中 */
    private Integer businessStatus;
}
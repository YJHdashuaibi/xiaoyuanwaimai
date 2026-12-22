package com.example.xiaoyuanwaimai.shop.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 资质变更提交结果 VO（接口设计文档 §4.6 POST /api/merchant/shop/cert 响应，接口清单 25）
 */
@Data
@Builder
public class ShopCertVO {

    /** PENDING_REVIEW */
    private String auditStatus;
}
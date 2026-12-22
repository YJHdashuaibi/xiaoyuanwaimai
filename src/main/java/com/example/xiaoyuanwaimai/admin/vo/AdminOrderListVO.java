package com.example.xiaoyuanwaimai.admin.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 订单监管列表项 VO（接口设计文档 §4.13 GET /api/admin/order 响应项，接口清单 64，FR-09-04）
 * 只读全量订单；userPhone 为用户手机号（脱敏，NFR-07），totalAmount 单位为分（D-06）
 */
@Data
@Builder
public class AdminOrderListVO {

    private Long id;

    private String orderNo;

    private Long shopId;

    private String shopName;

    /** 下单用户手机号（脱敏） */
    private String userPhone;

    /** 实付总额（分） */
    private Long totalAmount;

    /** 订单状态枚举（§5.2） */
    private String status;

    /** 下单时间 yyyy-MM-dd HH:mm:ss */
    private String createTime;
}
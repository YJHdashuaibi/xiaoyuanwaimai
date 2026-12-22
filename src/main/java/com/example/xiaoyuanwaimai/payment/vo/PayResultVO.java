package com.example.xiaoyuanwaimai.payment.vo;

import lombok.Data;

/**
 * 模拟支付结果 VO（接口清单 44）
 * 支付成功后订单 PENDING_PAYMENT → PENDING_ACCEPT
 */
@Data
public class PayResultVO {

    /** 支付流水号（幂等键） */
    private String paymentNo;

    /** 订单号 */
    private String orderNo;

    /** 支付状态：SUCCESS */
    private String status;

    /** 支付后订单状态：PENDING_ACCEPT */
    private String orderStatus;
}
package com.example.xiaoyuanwaimai.payment.constant;

/**
 * 支付常量（数据库设计文档 §5.13，payment_record）
 * channel：MOCK(模拟)/预留 WECHAT/ALIPAY；status：PENDING/SUCCESS/FAILED/REFUNDED
 */
public final class PaymentConstant {

    /** 支付通道：模拟支付（FR-06-05） */
    public static final String CHANNEL_MOCK = "MOCK";

    /** 待支付 */
    public static final String STATUS_PENDING = "PENDING";

    /** 支付成功 */
    public static final String STATUS_SUCCESS = "SUCCESS";

    /** 支付失败 */
    public static final String STATUS_FAILED = "FAILED";

    /** 已退款 */
    public static final String STATUS_REFUNDED = "REFUNDED";

    /** 模拟支付密码（FR-06-05：支付密码固定为 123456） */
    public static final String MOCK_PAY_PASSWORD = "123456";

    /** 模拟钱包余额（分），演示环境恒定充足，不真实扣减（FR-06-05） */
    public static final long MOCK_WALLET_BALANCE = 99999999L;

    private PaymentConstant() {
    }
}
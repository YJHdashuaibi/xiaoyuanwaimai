package com.example.xiaoyuanwaimai.payment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 支付记录实体（数据库设计文档 §5.13 payment_record 表，M06）
 * paymentNo 为业务幂等键（uk_payment_record_no，D-09，NFR-10）
 * channel：MOCK(模拟)/预留 WECHAT/ALIPAY（FR-06-05）
 */
@Data
@TableName("payment_record")
public class PaymentRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 支付流水号（业务幂等键） */
    private String paymentNo;

    /** 订单 → orders.id */
    private Long orderId;

    /** 冗余订单号（对账/审计便利） */
    private String orderNo;

    /** 支付人 → user.id */
    private Long userId;

    /** 实付金额（分） */
    private Long amount;

    /** 支付通道：MOCK(模拟)/预留 WECHAT/ALIPAY */
    private String channel;

    /** PENDING/SUCCESS/FAILED/REFUNDED */
    private String status;

    /** 支付成功时间 */
    private LocalDateTime payTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
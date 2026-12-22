package com.example.xiaoyuanwaimai.payment.service;

import com.example.xiaoyuanwaimai.payment.vo.PayResultVO;
import com.example.xiaoyuanwaimai.payment.vo.WalletVO;

/**
 * 支付服务（M06，接口清单 44，FR-06-05 模拟支付）
 * payment_no 幂等防重复回调（NFR-10）；支付成功后订单 PENDING_PAYMENT → PENDING_ACCEPT
 */
public interface PaymentService {

    /** 模拟支付（接口清单 44）：校验支付密码（固定 123456）与模拟钱包余额（恒定充足） */
    PayResultVO pay(Long userId, String orderNo, String payPassword);

    /** 模拟钱包（接口清单 44 扩展）：返回演示钱包余额，恒定充足（FR-06-05） */
    WalletVO getMockWallet(Long userId);
}
package com.example.xiaoyuanwaimai.payment.vo;

import lombok.Data;

/**
 * 模拟钱包 VO（FR-06-05 模拟支付扩展）
 */
@Data
public class WalletVO {

    /** 持有者 → user.id */
    private Long userId;

    /** 模拟余额（分），演示环境恒定充足 */
    private Long balance;

    /** 支付通道：MOCK */
    private String channel;
}
package com.example.xiaoyuanwaimai.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 模拟支付请求（接口清单 44，FR-06-05）
 */
@Data
public class PayRequest {

    /** 待支付订单号 */
    @NotBlank(message = "orderNo 不能为空")
    @Size(max = 32, message = "orderNo 长度非法")
    private String orderNo;

    /** 支付密码（FR-06-05：模拟支付固定为 123456） */
    @NotBlank(message = "payPassword 不能为空")
    @Pattern(regexp = "\\d{6}", message = "支付密码须为 6 位数字")
    private String payPassword;
}
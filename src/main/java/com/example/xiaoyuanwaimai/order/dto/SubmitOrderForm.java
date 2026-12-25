package com.example.xiaoyuanwaimai.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 提交订单表单（接口清单 43，FR-07-01，幂等）
 * orderNo 为客户端幂等键，重复提交返回原订单（1504 + data=原订单）
 */
@Data
public class SubmitOrderForm {

    /** 客户端幂等键：格式 yyyyMMddHHmmssSSS+4位随机 */
    @NotBlank(message = "orderNo 不能为空")
    @Size(max = 32, message = "orderNo 长度非法")
    private String orderNo;

    /** 店铺 id */
    @NotNull(message = "shopId 不能为空")
    private Long shopId;

    /** 发货地址 id（快照入订单） */
    @NotNull(message = "addressId 不能为空")
    private Long addressId;

    /** 订单备注，≤200 字 */
    @Size(max = 200, message = "remark 不能超过 200 字")
    private String remark;

    /** 默认 SELF_DELIVERY 商家自送 / SELF_PICKUP 自取 */
    private String deliveryType;

    /** 使用的优惠券 id（可空=不使用优惠券，B-05） */
    private Long couponId;

    /** 下单明细 */
    @NotEmpty(message = "items 不能为空")
    @Size(max = 50, message = "items 数量超限")
    @Valid
    private List<OrderItemForm> items;
}
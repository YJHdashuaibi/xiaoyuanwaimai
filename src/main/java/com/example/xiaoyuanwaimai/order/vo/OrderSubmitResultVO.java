package com.example.xiaoyuanwaimai.order.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 提交订单处理结果（M06）：
 * idempotent=false 正常新订单；idempotent=true 幂等命中（orderNo 已存在），
 * Controller 据此返回 1504 + data=原订单（接口设计文档 §4.10）
 */
@Data
@AllArgsConstructor
public class OrderSubmitResultVO {

    /** 订单数据（新订单或幂等命中的既有订单） */
    private OrderSubmitVO order;

    /** 是否幂等命中（1504 重复提交返回原订单） */
    private boolean idempotent;
}
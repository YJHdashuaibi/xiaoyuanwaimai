package com.example.xiaoyuanwaimai.order.vo;

import lombok.Data;

/**
 * 订单状态变更结果 VO（接口设计文档 §4.10/§4.11 通用响应 data）
 * 覆盖场景：取消（接口 47 → CANCELLED）、确认收货（接口 48 → COMPLETED）、商家接单（接口 51 → PREPARING）
 */
@Data
public class OrderStatusVO {

    /** 变更后的订单状态 */
    private String status;

    public static OrderStatusVO of(String status) {
        OrderStatusVO vo = new OrderStatusVO();
        vo.setStatus(status);
        return vo;
    }
}
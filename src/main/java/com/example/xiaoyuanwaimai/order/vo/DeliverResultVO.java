package com.example.xiaoyuanwaimai.order.vo;

import lombok.Data;

/**
 * 商家出餐/配送结果 VO（接口设计文档 §4.11 POST /api/merchant/order/{id}/deliver 响应，接口清单 52）
 * 出餐后返回预计送达/可取时间（FR-07-03/FR-07-04）
 */
@Data
public class DeliverResultVO {

    /** 变更后的订单状态 = DELIVERING */
    private String status;

    /** 预计送达/可取时间 yyyy-MM-dd HH:mm:ss */
    private String estimatedTime;

    public static DeliverResultVO of(String status, String estimatedTime) {
        DeliverResultVO vo = new DeliverResultVO();
        vo.setStatus(status);
        vo.setEstimatedTime(estimatedTime);
        return vo;
    }
}
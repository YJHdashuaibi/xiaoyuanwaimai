package com.example.xiaoyuanwaimai.order.vo;

import lombok.Data;

/**
 * 订单状态时间线项 VO（接口设计文档 §4.10 GET /api/order/{id} statusLogs，接口清单 46/50）
 * 直接取自 order_status_log 全量留痕（FR-07-04，D-08）
 */
@Data
public class StatusLogVO {

    /** 变更后状态 */
    private String toStatus;

    /** 触发动作：CREATE/PAY_SUCCESS/ACCEPT/DELIVER/COMPLETE/CANCEL/CANCEL_TIMEOUT */
    private String action;

    /** 操作方：USER/MERCHANT/SYSTEM/ADMIN */
    private String operatorType;

    /** 发生时间 yyyy-MM-dd HH:mm:ss */
    private String time;
}
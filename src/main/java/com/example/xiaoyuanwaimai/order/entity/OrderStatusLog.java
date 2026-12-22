package com.example.xiaoyuanwaimai.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单状态日志实体（数据库设计文档 §5.12 order_status_log 表，M07）
 * 状态变更必写全量留痕（FR-07-04，D-10）；首条 from_status 为 NULL
 */
@Data
@TableName("order_status_log")
public class OrderStatusLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 订单 → orders.id */
    private Long orderId;

    /** 变更前状态（首条为 NULL-PENDING_PAYMENT） */
    private String fromStatus;

    /** 变更后状态 */
    private String toStatus;

    /** 触发动作：CREATE/PAY_SUCCESS/ACCEPT/DELIVER/COMPLETE/CANCEL/CANCEL_TIMEOUT */
    private String action;

    /** 操作方：USER/MERCHANT/SYSTEM/ADMIN */
    private String operatorType;

    /** 操作人 id（SYSTEM 为 NULL） */
    private Long operatorId;

    /** 备注（如超时原因） */
    private String remark;

    private LocalDateTime createTime;
}
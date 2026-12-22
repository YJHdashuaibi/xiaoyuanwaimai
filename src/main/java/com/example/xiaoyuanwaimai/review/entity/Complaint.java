package com.example.xiaoyuanwaimai.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 投诉实体（数据库设计文档 §5.15 complaint 表，M08）
 * 状态机：PENDING/PROCESSING/RESOLVED/REJECTED（接口设计文档 §5.4）
 * complaint_no 唯一（uk_complaint_no，格式 CPyyyyMMddHHmmssXXXXX）
 */
@Data
@TableName("complaint")
public class Complaint {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 投诉编号（唯一） */
    private String complaintNo;

    /** 投诉人 → user.id */
    private Long userId;

    /** 关联订单 → orders.id（对店铺投诉可空） */
    private Long orderId;

    /** 被投诉店铺 → shop.id */
    private Long shopId;

    /** 原因类型：FOOD_SAFETY/SERVICE/DELIVERY/PRICE/OTHER */
    private String reasonType;

    /** 投诉描述（≤500 字） */
    private String content;

    /** 截图（逗号分隔路径） */
    private String images;

    /** PENDING/PROCESSING/RESOLVED/REJECTED */
    private String status;

    /** 处理结果描述 */
    private String result;

    /** 处理管理员 → user.id */
    private Long handlerId;

    /** 处理时间 */
    private LocalDateTime handleTime;

    /** 提交时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
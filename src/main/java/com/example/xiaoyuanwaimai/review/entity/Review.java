package com.example.xiaoyuanwaimai.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单评价实体（数据库设计文档 §5.14 review 表，M08）
 * 一单一评：uk_review_order 唯一索引 + 1601 前置校验防重复（FR-08-01）
 */
@Data
@TableName("review")
public class Review {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 订单 → orders.id，一单一评（uk_review_order） */
    private Long orderId;

    /** 评价人 → user.id */
    private Long userId;

    /** 店铺 → shop.id（评分聚合） */
    private Long shopId;

    /** 评分 1~5 星（FR-08-01） */
    private Integer rating;

    /** 文字评价（≤500 字） */
    private String content;

    /** 评价时间 */
    private LocalDateTime createTime;

    @TableLogic
    private Integer deleted;
}
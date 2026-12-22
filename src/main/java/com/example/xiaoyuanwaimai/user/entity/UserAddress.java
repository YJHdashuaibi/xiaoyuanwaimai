package com.example.xiaoyuanwaimai.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 收货地址实体（数据库设计文档 §5.2 user_address 表）
 */
@Data
@TableName("user_address")
public class UserAddress {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户 → user.id */
    private Long userId;

    /** 收货人姓名 */
    private String receiverName;

    /** 收货电话 */
    private String receiverPhone;

    /** 收货地址详情 */
    private String detail;

    /** 是否默认：1=是 0=否 */
    private Integer defaultFlag;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
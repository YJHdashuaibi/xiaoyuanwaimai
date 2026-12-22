package com.example.xiaoyuanwaimai.merchant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商家入驻申请实体（数据库设计文档 §5.3 merchant_apply 表）
 */
@Data
@TableName("merchant_apply")
public class MerchantApply {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 申请编号（唯一，幂等） */
    private String applyNo;

    /** 商家账号 → user.id */
    private Long merchantUserId;

    /** 申请店铺名称 */
    private String shopName;

    /** 营业地址（校园周边） */
    private String shopAddress;

    /** 分类枚举：FAST_FOOD/DRINK/MEAL/FRUIT/OTHER */
    private String shopCategory;

    /** 联系人 */
    private String contactName;

    /** 联系电话 */
    private String contactPhone;

    /** 店铺简介 */
    private String description;

    /** PENDING/APPROVED/REJECTED */
    private String auditStatus;

    /** 驳回原因（REJECTED 时必填） */
    private String rejectReason;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
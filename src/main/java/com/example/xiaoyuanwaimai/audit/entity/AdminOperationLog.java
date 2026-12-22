package com.example.xiaoyuanwaimai.audit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理操作日志实体（数据库设计文档 §5.16 admin_operation_log 表，可选表 NFR-08）
 * OFF_SHELF 下架店铺等管理动作留痕：action=DISABLE_SHOP，target_type=SHOP
 */
@Data
@TableName("admin_operation_log")
public class AdminOperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 操作管理员 → user.id */
    private Long operatorId;

    /** 操作方角色（默认 ADMIN） */
    private String operatorRole;

    /** 操作动作：DISABLE_USER/DISABLE_SHOP 等 */
    private String action;

    /** 对象类型：USER/SHOP/COMPLAINT… */
    private String targetType;

    /** 对象 id */
    private Long targetId;

    /** 操作详情 */
    private String detail;

    /** 操作时间 */
    private LocalDateTime createTime;
}
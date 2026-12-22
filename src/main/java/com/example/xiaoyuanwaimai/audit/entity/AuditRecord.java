package com.example.xiaoyuanwaimai.audit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审核记录实体（数据库设计文档 §5.5 audit_record 表，D-10：审核记录永不删除）
 */
@Data
@TableName("audit_record")
public class AuditRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 审核对象类型：SHOP_APPLY(入驻)/SHOP_INFO(店铺资质变更) */
    private String targetType;

    /** 对应目标主键 id */
    private Long targetId;

    /** 审核管理员 → user.id */
    private Long operatorId;

    /** 审核动作：APPROVE/REJECT */
    private String action;

    /** 备注/驳回理由 */
    private String remark;

    private LocalDateTime createTime;
}
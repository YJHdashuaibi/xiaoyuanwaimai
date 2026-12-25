package com.example.xiaoyuanwaimai.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会员开通记录实体（数据库设计文档 §5.18 membership 表，B-10 会员）
 * status：1=生效中 0=已失效；到期后重新开通视为续期
 */
@Data
@TableName("membership")
public class Membership {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 会员用户 → user.id（1用户可多条开通历史，最新一条为当前态） */
    private Long userId;

    /** 套餐类型：MONTH=月度 YEAR=年度（MemberCycleConstant） */
    private String cycleType;

    /** 本次生效起始时间 */
    private LocalDateTime startTime;

    /** 本次生效结束时间（会员是否有效 = status=1 且 end_time > now） */
    private LocalDateTime endTime;

    /** 1=生效中 0=已失效 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /** 逻辑删除（D-10） */
    @TableLogic
    private Integer deleted;
}
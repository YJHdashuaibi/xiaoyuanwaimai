package com.example.xiaoyuanwaimai.user.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会员状态 VO（B-10，办理页/我的页共用）
 */
@Data
@Builder
public class MemberVO {

    /** 会员记录 id（无记录为 null） */
    private Long id;

    /** 套餐类型：MONTH=月度 YEAR=年度 */
    private String cycleType;

    /** 本次生效起始时间 */
    private LocalDateTime startTime;

    /** 本次生效结束时间 */
    private LocalDateTime endTime;

    /** 当前是否生效中（status=1 且未到期） */
    private Boolean active;
}
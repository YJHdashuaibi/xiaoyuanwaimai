package com.example.xiaoyuanwaimai.common.constant;

/**
 * 会员套餐类型常量（B-10 会员）
 * MONTH=月度会员（30 天），YEAR=年度会员（365 天）
 */
public final class MemberCycleConstant {

    /** 月度会员 */
    public static final String MONTH = "MONTH";

    /** 年度会员 */
    public static final String YEAR = "YEAR";

    /** 月卡时长（天） */
    public static final int MONTH_DAYS = 30;

    /** 年卡时长（天） */
    public static final int YEAR_DAYS = 365;

    private MemberCycleConstant() {
    }
}
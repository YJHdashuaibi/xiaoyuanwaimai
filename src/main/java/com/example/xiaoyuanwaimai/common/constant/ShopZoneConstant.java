package com.example.xiaoyuanwaimai.common.constant;

/**
 * 配送商圈（区域）常量：shop.zone 枚举值统一在此收敛
 * 学生端定位切换配送区域，按商圈过滤可配送店铺（需求扩展：多区域点餐）
 */
public final class ShopZoneConstant {

    /** 大学城美食街商圈 */
    public static final String SCHOOL_TOWN = "SCHOOL_TOWN";

    /** 南门商业广场商圈 */
    public static final String SOUTH_GATE = "SOUTH_GATE";

    /** 北门小吃街商圈 */
    public static final String NORTH_GATE = "NORTH_GATE";

    private ShopZoneConstant() {
    }
}
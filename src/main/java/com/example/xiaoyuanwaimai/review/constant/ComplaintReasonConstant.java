package com.example.xiaoyuanwaimai.review.constant;

/**
 * 投诉原因类型常量（数据库设计文档 §5.15 reason_type，接口设计文档 §4.12 POST /api/review/complaint）
 */
public final class ComplaintReasonConstant {

    /** 食品安全 */
    public static final String FOOD_SAFETY = "FOOD_SAFETY";

    /** 服务问题 */
    public static final String SERVICE = "SERVICE";

    /** 配送问题 */
    public static final String DELIVERY = "DELIVERY";

    /** 价格问题 */
    public static final String PRICE = "PRICE";

    /** 其他 */
    public static final String OTHER = "OTHER";

    private ComplaintReasonConstant() {
    }
}
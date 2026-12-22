package com.example.xiaoyuanwaimai.order.vo;

import lombok.Data;

/**
 * 今日营业统计 VO（接口设计文档 §4.11 GET /api/merchant/order/statistics 响应，接口清单 53，FR-07-06）
 * todayAmount 单位为分（D-06）；todaySales 今日售出份数 = Σ今日订单明细 quantity
 * monthSales 直接取 shop.month_sales 冗余字段（FR-05-01 学生端展示口径一致）
 */
@Data
public class StatisticsVO {

    /** 今日订单数 */
    private Long todayOrderCount;

    /** 今日订单总金额（分） */
    private Long todayAmount;

    /** 今日售出份数 */
    private Long todaySales;

    /** 本月累计售出份数（冗余至 shop.month_sales） */
    private Integer monthSales;

    /** 本店待接单数量 */
    private Long pendingAcceptCount;
}
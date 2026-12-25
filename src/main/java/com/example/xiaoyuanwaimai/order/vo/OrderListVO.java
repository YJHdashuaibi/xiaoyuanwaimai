package com.example.xiaoyuanwaimai.order.vo;

import lombok.Data;

/**
 * 我的订单列表项 VO（接口设计文档 §4.10 GET /api/order/list 响应，接口清单 45）
 * dishSummary 菜品摘要示例：黄焖鸡米饭x2、卤蛋x1
 */
@Data
public class OrderListVO {

    /** 订单 id */
    private Long id;

    /** 订单号 */
    private String orderNo;

    /** 店铺 id */
    private Long shopId;

    /** 店铺名称 */
    private String shopName;

    /** 店铺招牌图 */
    private String shopLogo;

    /** 实付总额（分） */
    private Long totalAmount;

    /** 状态机六态 */
    private String status;

    /** 配送优先级：1=会员优先配送（B-10） 0=普通 */
    private Integer priority;

    /** 创建时间 yyyy-MM-dd HH:mm:ss */
    private String createTime;

    /** 菜品摘要：黑椒牛柳饭x2、香脆鸡米花x1 */
    private String dishSummary;
}
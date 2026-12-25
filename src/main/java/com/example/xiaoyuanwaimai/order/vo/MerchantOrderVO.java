package com.example.xiaoyuanwaimai.order.vo;

import lombok.Data;

/**
 * 本店订单列表项 VO（接口设计文档 §4.11 GET /api/merchant/order/list 响应，接口清单 49）
 * 商家工作台：只展示本店订单，receiverPhone 脱敏（NFR-07）
 */
@Data
public class MerchantOrderVO {

    /** 订单 id */
    private Long id;

    /** 订单号 */
    private String orderNo;

    /** 实付总额（分） */
    private Long totalAmount;

    /** 状态机六态 */
    private String status;

    /** 配送优先级：1=会员优先配送（B-10，置顶展示） 0=普通 */
    private Integer priority;

    /** 创建时间 yyyy-MM-dd HH:mm:ss */
    private String createTime;

    /** 菜品摘要：黑椒牛柳饭x2、香脆鸡米花x1 */
    private String dishSummary;

    /** 收货电话（脱敏 138****1111） */
    private String receiverPhone;

    /** 配送地址 */
    private String receiverAddress;

    /** 订单备注（如"不要辣"） */
    private String remark;
}
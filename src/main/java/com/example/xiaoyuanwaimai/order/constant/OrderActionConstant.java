package com.example.xiaoyuanwaimai.order.constant;

/**
 * 订单状态日志动作常量（数据库设计文档 §5.12，order_status_log.action）
 * CREATE(下单生成)/PAY_SUCCESS/ACCEPT/DELIVER/COMPLETE/CANCEL/CANCEL_TIMEOUT
 */
public final class OrderActionConstant {

    /** 下单生成 */
    public static final String CREATE = "CREATE";

    /** 支付成功 */
    public static final String PAY_SUCCESS = "PAY_SUCCESS";

    /** 商家接单 */
    public static final String ACCEPT = "ACCEPT";

    /** 开始配送 */
    public static final String DELIVER = "DELIVER";

    /** 完成订单 */
    public static final String COMPLETE = "COMPLETE";

    /** 取消订单 */
    public static final String CANCEL = "CANCEL";

    /** 超时自动取消 */
    public static final String CANCEL_TIMEOUT = "CANCEL_TIMEOUT";

    private OrderActionConstant() {
    }
}
package com.example.xiaoyuanwaimai.common.result;

import lombok.Getter;

/**
 * 错误码定义（接口设计文档 §2，与 code/message 一一对应）
 * 200 与 4xx/5xx 为通用 HTTP 状态码，1001~1702 为业务错误码
 */
@Getter
public enum ResultCode {

    // ============ 通用 ============
    SUCCESS(200, "成功"),
    BAD_REQUEST(400, "参数错误"),
    UNAUTHORIZED(401, "未认证"),
    FORBIDDEN(403, "无权限"),
    NOT_FOUND(404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, "方法不允许"),
    INTERNAL_ERROR(500, "服务器内部错误"),

    // ============ 认证/注册（M01） ============
    LOGIN_FAILED(1001, "手机号或密码错误"),
    PHONE_EXISTS(1002, "手机号已注册"),
    ACCOUNT_BANNED(1003, "账号已被封禁"),

    // ============ 审核（M02） ============
    APPLY_NOT_FOUND(1101, "未找到入驻申请记录"),
    AUDIT_STATUS_ERROR(1102, "审核状态不允许该操作"),
    CERT_REVIEWING(1103, "资质变更审核中，暂不可再提交"),
    APPLY_IN_PROGRESS(1104, "已有在途入驻申请，暂不可重复提交"),

    // ============ 店铺（M03） ============
    SHOP_NOT_FOUND(1201, "店铺不存在或已被删除"),
    SHOP_NOT_APPROVED(1202, "店铺未通过审核，禁止营业操作"),
    SHOP_DISABLED(1203, "店铺已被平台停用"),
    SHOP_NOT_IN_OPEN_HOURS(1204, "当前非营业时间，无法下单"),
    SHOP_CLOSED(1205, "店铺已打烊（休息中）"),

    // ============ 菜单（M04） ============
    CATEGORY_NOT_FOUND(1301, "菜品分类不存在"),
    DISH_NOT_FOUND(1302, "菜品不存在或已下架"),
    CATEGORY_HAS_DISH(1303, "分类下存在菜品，禁止删除"),

    // ============ 购物车（M06） ============
    CART_ITEM_NOT_FOUND(1401, "购物车条目不存在"),
    CART_EMPTY(1402, "购物车为空，未生成订单"),

    // ============ 订单/支付（M06/M07） ============
    ORDER_NOT_FOUND(1501, "订单不存在"),
    ORDER_STATUS_ERROR(1502, "订单状态不允许当前操作"),
    BELOW_MIN_PRICE(1503, "未达起送价，无法下单"),
    ORDER_IDEMPOTENT(1504, "订单重复提交（幂等，返回已存在订单）"),
    ORDER_NO_PERMISSION(1505, "无权操作该订单（非本人/非本店）"),
    PAY_ORDER_STATUS_ERROR(1506, "订单已支付或状态异常"),
    PAY_AMOUNT_MISMATCH(1507, "支付金额与订单金额不一致"),
    PAY_PASSWORD_ERROR(1508, "支付密码错误"),
    PAY_BALANCE_NOT_ENOUGH(1509, "余额不足，无法支付"),

    // ============ 评价（M08） ============
    REVIEW_EXISTS(1601, "该订单已评价"),
    REVIEW_NOT_COMPLETED(1602, "仅已完成的订单可评价"),

    // ============ 投诉（M08） ============
    COMPLAINT_NOT_FOUND(1701, "投诉不存在"),
    COMPLAINT_STATUS_ERROR(1702, "投诉状态不允许当前操作（如重复处理）"),

    // ============ 优惠券（B-05） ============
    COUPON_NOT_FOUND(1801, "优惠券不存在或已删除"),
    COUPON_NOT_USABLE(1802, "优惠券不满足使用条件"),

    // ============ 会员（B-10） ============
    MEMBER_CYCLE_INVALID(1901, "会员套餐类型非法");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
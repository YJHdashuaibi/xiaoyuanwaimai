package com.example.xiaoyuanwaimai.admin.constant;

/**
 * 管理操作日志动作常量（数据库设计文档 §5.16，NFR-08）
 * 敏感操作留痕：封禁/解封用户、停用/启用店铺、下架店铺等
 */
public final class AdminOperationConstant {

    /** 操作：封禁用户 */
    public static final String ACTION_DISABLE_USER = "DISABLE_USER";

    /** 操作：解封用户 */
    public static final String ACTION_ENABLE_USER = "ENABLE_USER";

    /** 操作：停用店铺 */
    public static final String ACTION_DISABLE_SHOP = "DISABLE_SHOP";

    /** 操作：启用店铺 */
    public static final String ACTION_ENABLE_SHOP = "ENABLE_SHOP";

    /** 对象类型：用户 */
    public static final String TARGET_USER = "USER";

    /** 对象类型：店铺 */
    public static final String TARGET_SHOP = "SHOP";

    private AdminOperationConstant() {
    }
}
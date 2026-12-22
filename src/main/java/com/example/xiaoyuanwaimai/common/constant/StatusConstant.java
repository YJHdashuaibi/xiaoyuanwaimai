package com.example.xiaoyuanwaimai.common.constant;

/**
 * 通用状态常量：1=正常/启用/有效，0=封禁/停用/无效
 * 约定见数据库设计文档 §5 user.status、shop.status 等
 */
public final class StatusConstant {

    /** 正常 / 有效 */
    public static final Integer ENABLED = 1;

    /** 封禁 / 停用 / 无效 */
    public static final Integer DISABLED = 0;

    private StatusConstant() {
    }
}
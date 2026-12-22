package com.example.xiaoyuanwaimai.common.constant;

/**
 * 角色常量（数据库设计文档 §5.1 role 字段；D-03 单表 + 角色字段）
 * user.role：STUDENT 学生 / MERCHANT 商家 / ADMIN 管理员
 */
public final class RoleConstant {

    /** 学生 */
    public static final String STUDENT = "STUDENT";

    /** 商家 */
    public static final String MERCHANT = "MERCHANT";

    /** 管理员 */
    public static final String ADMIN = "ADMIN";

    private RoleConstant() {
    }
}
package com.example.xiaoyuanwaimai.security.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 角色鉴权（系统设计文档 §5.1 / §4.3 角色访问控制边界）
 * 标注于 Controller/方法上，声明可访问的角色集合；
 * 由 JwtInterceptor 前置校验，不匹配返回 403。
 * 示例：@RequireRole(RoleConstant.MERCHANT)
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {

    /** 允许访问的角色，如 {"STUDENT"} / {"MERCHANT"} / {"ADMIN"} */
    String[] value();
}
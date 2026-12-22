package com.example.xiaoyuanwaimai.security.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 要求登录（系统设计文档 §5.1）
 * 标注于 Controller/方法上，表示该接口必须在登录态下访问（携带有效 JWT）。
 * 默认拦截器对非白名单请求即强制登录，此注解用于语义声明与后续扩展。
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireLogin {
}
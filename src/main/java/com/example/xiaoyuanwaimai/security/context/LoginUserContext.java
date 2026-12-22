package com.example.xiaoyuanwaimai.security.context;

/**
 * 登录用户上下文（系统设计文档 §5.1 / D-05）
 * 请求处理期间由 JwtInterceptor 填充，供 Controller/Service 读取当前登录用户，
 * 禁止信任前端传参的身份信息（AC-10 防水平越权）。
 */
public final class LoginUserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private LoginUserContext() {
    }

    public static void set(LoginUser loginUser) {
        HOLDER.set(loginUser);
    }

    /** 当前登录用户，未登录返回 null（白名单场景） */
    public static LoginUser get() {
        return HOLDER.get();
    }

    /** 当前登录用户，未登录抛出 IllegalStateException */
    public static LoginUser require() {
        LoginUser loginUser = HOLDER.get();
        if (loginUser == null) {
            throw new IllegalStateException("未登录，无法获取用户上下文");
        }
        return loginUser;
    }

    public static Long getUserId() {
        LoginUser loginUser = HOLDER.get();
        return loginUser == null ? null : loginUser.getUserId();
    }

    public static String getRole() {
        LoginUser loginUser = HOLDER.get();
        return loginUser == null ? null : loginUser.getRole();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
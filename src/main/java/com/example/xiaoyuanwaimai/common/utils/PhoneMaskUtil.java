package com.example.xiaoyuanwaimai.common.utils;

/**
 * 手机号脱敏工具（NFR-07：138****1111）
 * 敏感字段：返回体对手机号脱敏，日志过滤密码与 Token
 */
public final class PhoneMaskUtil {

    private PhoneMaskUtil() {
    }

    /**
     * 手机号脱敏：保留前 3 位与后 4 位，中间以 **** 替代
     * 非法/空值返回 null，避免泄漏
     */
    public static String mask(String phone) {
        if (phone == null || phone.length() < 7) {
            return null;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
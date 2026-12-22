package com.example.xiaoyuanwaimai.common.utils;

/**
 * 昵称脱敏工具（NFR-07，接口设计文档 §4.12 商家评价列表示例「阿**」）
 * 规则：保留首字，其余以 ** 替代；空/单字返回原样
 */
public final class NicknameMaskUtil {

    private NicknameMaskUtil() {
    }

    /**
     * 昵称脱敏：保留首字符，其余以 ** 替代（如「阿豪」→「阿**」）
     * 空值返回 null；单字昵称无需脱敏
     */
    public static String mask(String nickname) {
        if (nickname == null) {
            return null;
        }
        String s = nickname.trim();
        if (s.isEmpty()) {
            return null;
        }
        if (s.length() <= 1) {
            return s;
        }
        return s.substring(0, 1) + "**";
    }
}
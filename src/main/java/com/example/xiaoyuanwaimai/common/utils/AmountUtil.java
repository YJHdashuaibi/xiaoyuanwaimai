package com.example.xiaoyuanwaimai.common.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 金额工具类（D-06 金额以「分」为单位 BIGINT 存储）
 * 数据库与接口协议统一使用「分」（long），本类仅提供必要的分/元换算，
 * 供统计、报表等展示场景使用，业务传参与落库一律使用分，禁止小数。
 */
public final class AmountUtil {

    private AmountUtil() {
    }

    /** 分 → 元（两位小数，用于统计展示） */
    public static BigDecimal fenToYuan(Long fen) {
        if (fen == null) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(fen).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    /** 元（字符串，如 "15.5"）→ 分，非法输入返回 null */
    public static Long yuanToFen(String yuan) {
        if (yuan == null || yuan.isBlank()) {
            return null;
        }
        try {
            BigDecimal y = new BigDecimal(yuan);
            return y.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).longValue();
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
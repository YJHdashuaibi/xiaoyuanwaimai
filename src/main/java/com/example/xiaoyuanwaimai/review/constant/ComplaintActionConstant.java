package com.example.xiaoyuanwaimai.review.constant;

/**
 * 投诉处理动作常量（接口设计文档 §4.12 POST /api/admin/complaint/{id}/handle，FR-08-03）
 * NONE 仅记录结论 / WARN 责令整改 / OFF_SHELF 下架店铺（同时停用店铺并记操作日志，NFR-08）
 */
public final class ComplaintActionConstant {

    /** 仅记录结论 */
    public static final String NONE = "NONE";

    /** 责令整改 */
    public static final String WARN = "WARN";

    /** 下架店铺 */
    public static final String OFF_SHELF = "OFF_SHELF";

    private ComplaintActionConstant() {
    }
}
package com.example.xiaoyuanwaimai.review.constant;

/**
 * 投诉状态机常量（数据库设计文档 §5.15，接口设计文档 §4.12）
 * PENDING 待处理 → PROCESSING 处理中 → RESOLVED 已处理 / REJECTED 已驳回
 * 管理员处理即落 RESOLVED，重复处理返回 1702（FR-08-03/04）
 */
public final class ComplaintStatusConstant {

    /** 待处理 */
    public static final String PENDING = "PENDING";

    /** 处理中 */
    public static final String PROCESSING = "PROCESSING";

    /** 已处理 */
    public static final String RESOLVED = "RESOLVED";

    /** 已驳回 */
    public static final String REJECTED = "REJECTED";

    private ComplaintStatusConstant() {
    }
}
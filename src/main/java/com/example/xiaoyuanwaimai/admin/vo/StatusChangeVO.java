package com.example.xiaoyuanwaimai.admin.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 用户/店铺状态变更结果 VO（接口设计文档 §4.13 PUT /api/admin/user/{id}/status、PUT /api/admin/shop/{id}/status）
 * 响应结构：用户 {status}；店铺 {id, status}
 */
@Data
@Builder
public class StatusChangeVO {

    /** 店铺 id（用户封禁接口不返回该字段） */
    private Long id;

    /** 变更后状态：0=封禁/停用 1=解封/启用 */
    private Integer status;
}
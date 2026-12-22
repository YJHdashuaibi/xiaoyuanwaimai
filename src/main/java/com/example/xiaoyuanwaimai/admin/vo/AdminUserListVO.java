package com.example.xiaoyuanwaimai.admin.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 用户管理列表项 VO（接口设计文档 §4.13 GET /api/admin/user 响应项，接口清单 60）
 * phone 一律脱敏（NFR-07）
 */
@Data
@Builder
public class AdminUserListVO {

    private Long id;

    /** 脱敏手机号（NFR-07） */
    private String phone;

    private String nickname;

    /** STUDENT/MERCHANT/ADMIN */
    private String role;

    /** 1=正常 0=封禁（FR-09-02） */
    private Integer status;

    /** 注册时间 yyyy-MM-dd HH:mm:ss */
    private String createTime;
}
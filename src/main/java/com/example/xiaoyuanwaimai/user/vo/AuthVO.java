package com.example.xiaoyuanwaimai.user.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 注册/登录响应 VO（接口设计文档 §4.1）
 */
@Data
@Builder
public class AuthVO {

    private Long userId;

    /** JWT token，后续请求头 Authorization: Bearer <token> */
    private String token;

    private String nickname;

    /** 头像 URL，可能为空（注册后未设置） */
    private String avatar;

    private String role;
}
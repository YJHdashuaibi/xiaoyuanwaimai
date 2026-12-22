package com.example.xiaoyuanwaimai.security.context;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录用户信息（JWT 载荷解析结果）
 * userId / nickname / role，与接口设计文档注册登录响应中的用户基本信息对应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser {

    private Long userId;

    private String nickname;

    private String role;
}
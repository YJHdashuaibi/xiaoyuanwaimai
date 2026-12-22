package com.example.xiaoyuanwaimai.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 注册请求（接口设计文档 §4.1 POST /api/auth/register）
 */
@Data
public class RegisterRequest {

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1\\d{10}$", message = "手机号格式非法，须为 11 位")
    private String phone;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度须为 6~20 位")
    private String password;

    @NotBlank(message = "昵称不能为空")
    @Size(max = 30, message = "昵称最长 30 字符")
    private String nickname;

    /** 注册角色：STUDENT/MERCHANT，默认 STUDENT；ADMIN 不可自行注册（D-03） */
    private String role;
}
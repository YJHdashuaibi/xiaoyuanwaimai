package com.example.xiaoyuanwaimai.user.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改个人信息请求（接口设计文档 §4.2 PUT /api/user/info）
 */
@Data
public class UpdateInfoRequest {

    @Size(max = 30, message = "昵称最长 30 字符")
    private String nickname;

    private String avatar;
}
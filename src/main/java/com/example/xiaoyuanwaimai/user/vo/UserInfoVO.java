package com.example.xiaoyuanwaimai.user.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 当前用户信息 VO（接口设计文档 §4.2 GET /api/user/info）
 * phone 已脱敏（NFR-07）
 */
@Data
@Builder
public class UserInfoVO {

    private Long id;

    private String phone;

    private String nickname;

    private String avatar;

    private String role;

    /** 1=正常 0=封禁 */
    private Integer status;

    private String createTime;
}
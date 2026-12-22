package com.example.xiaoyuanwaimai.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体（数据库设计文档 §5.1 user 表，D-03 统一用户表 + 角色字段）
 */
@Data
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 手机号（登录账号），唯一 */
    private String phone;

    /** BCrypt 密文（NFR-04），不回传 */
    private String password;

    /** 昵称 */
    private String nickname;

    /** 头像 URL */
    private String avatar;

    /** 角色：STUDENT/MERCHANT/ADMIN */
    private String role;

    /** 1=正常 0=封禁（FR-09-02） */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /** 逻辑删除（D-10） */
    @TableLogic
    private Integer deleted;

}
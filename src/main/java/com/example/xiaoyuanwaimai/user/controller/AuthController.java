package com.example.xiaoyuanwaimai.user.controller;

import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.user.dto.LoginRequest;
import com.example.xiaoyuanwaimai.user.dto.RegisterRequest;
import com.example.xiaoyuanwaimai.user.service.UserService;
import com.example.xiaoyuanwaimai.user.vo.AuthVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口（M01，接口清单 1~2 号，公开）
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    /** 注册即登录，返回 token（FR-01-01） */
    @PostMapping("/register")
    public Result<AuthVO> register(@Valid @RequestBody RegisterRequest request) {
        return Result.success(userService.register(
                request.getPhone(), request.getPassword(), request.getNickname(), request.getRole()));
    }

    /** 用户登录（FR-01-02） */
    @PostMapping("/login")
    public Result<AuthVO> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(userService.login(request.getPhone(), request.getPassword()));
    }
}
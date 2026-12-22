package com.example.xiaoyuanwaimai.user.controller;

import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.security.annotation.RequireRole;
import com.example.xiaoyuanwaimai.security.context.LoginUser;
import com.example.xiaoyuanwaimai.security.context.LoginUserContext;
import com.example.xiaoyuanwaimai.user.dto.AddressRequest;
import com.example.xiaoyuanwaimai.user.dto.ChangePasswordRequest;
import com.example.xiaoyuanwaimai.user.dto.UpdateInfoRequest;
import com.example.xiaoyuanwaimai.user.service.UserService;
import com.example.xiaoyuanwaimai.user.vo.AddressVO;
import com.example.xiaoyuanwaimai.user.vo.UserInfoVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户接口（M01，接口清单 3~10 号，登录用户）
 * 身份一律取自 LoginUserContext，禁止信任前端 userId（AC-10）
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /** 获取当前用户信息（接口清单 3） */
    @GetMapping("/info")
    public Result<UserInfoVO> info() {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(userService.getUserInfo(loginUser.getUserId()));
    }

    /** 修改个人信息（接口清单 4） */
    @PutMapping("/info")
    public Result<Void> updateInfo(@Valid @RequestBody UpdateInfoRequest request) {
        LoginUser loginUser = LoginUserContext.require();
        userService.updateInfo(loginUser.getUserId(), request);
        return Result.success(null);
    }

    /** 修改密码（接口清单 5） */
    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        LoginUser loginUser = LoginUserContext.require();
        userService.changePassword(loginUser.getUserId(), request);
        return Result.success(null);
    }

    /** 收货地址列表（接口清单 6，学生） */
    @RequireRole(RoleConstant.STUDENT)
    @GetMapping("/address")
    public Result<List<AddressVO>> listAddress() {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(userService.listAddress(loginUser.getUserId()));
    }

    /** 新增收货地址（接口清单 7，学生） */
    @RequireRole(RoleConstant.STUDENT)
    @PostMapping("/address")
    public Result<AddressVO> addAddress(@Valid @RequestBody AddressRequest request) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(userService.addAddress(loginUser.getUserId(), request));
    }

    /** 修改收货地址（接口清单 8，学生） */
    @RequireRole(RoleConstant.STUDENT)
    @PutMapping("/address/{id}")
    public Result<AddressVO> updateAddress(@PathVariable("id") Long id, @RequestBody AddressRequest request) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(userService.updateAddress(loginUser.getUserId(), id, request));
    }

    /** 删除收货地址（接口清单 9，学生） */
    @RequireRole(RoleConstant.STUDENT)
    @DeleteMapping("/address/{id}")
    public Result<Void> deleteAddress(@PathVariable("id") Long id) {
        LoginUser loginUser = LoginUserContext.require();
        userService.deleteAddress(loginUser.getUserId(), id);
        return Result.success(null);
    }

    /** 设为默认地址（接口清单 10，学生） */
    @RequireRole(RoleConstant.STUDENT)
    @PutMapping("/address/{id}/default")
    public Result<Void> setDefaultAddress(@PathVariable("id") Long id) {
        LoginUser loginUser = LoginUserContext.require();
        userService.setDefaultAddress(loginUser.getUserId(), id);
        return Result.success(null);
    }
}
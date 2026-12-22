package com.example.xiaoyuanwaimai.user.service;

import com.example.xiaoyuanwaimai.user.dto.AddressRequest;
import com.example.xiaoyuanwaimai.user.dto.ChangePasswordRequest;
import com.example.xiaoyuanwaimai.user.dto.UpdateInfoRequest;
import com.example.xiaoyuanwaimai.user.vo.AddressVO;
import com.example.xiaoyuanwaimai.user.vo.AuthVO;
import com.example.xiaoyuanwaimai.user.vo.UserInfoVO;

import java.util.List;

/**
 * 用户模块服务（M01，接口清单 1~10 号）
 */
public interface UserService {

    /** 注册：校验手机号唯一 → BCrypt 加密 → 签发 JWT（FR-01-01） */
    AuthVO register(String phone, String password, String nickname, String role);

    /** 登录：校验密码 + 账号状态 → 签发 JWT（FR-01-02） */
    AuthVO login(String phone, String password);

    /** 当前用户信息（phone 脱敏） */
    UserInfoVO getUserInfo(Long userId);

    /** 修改个人信息 */
    void updateInfo(Long userId, UpdateInfoRequest request);

    /** 修改密码：校验原密码 */
    void changePassword(Long userId, ChangePasswordRequest request);

    /** 收货地址列表 */
    List<AddressVO> listAddress(Long userId);

    /** 新增收货地址，返回含 id */
    AddressVO addAddress(Long userId, AddressRequest request);

    /** 修改收货地址 */
    AddressVO updateAddress(Long userId, Long addressId, AddressRequest request);

    /** 删除收货地址（逻辑删除，默认地址被删时自动指定最近地址为默认） */
    void deleteAddress(Long userId, Long addressId);

    /** 设为默认地址（同用户仅保留一个默认） */
    void setDefaultAddress(Long userId, Long addressId);
}
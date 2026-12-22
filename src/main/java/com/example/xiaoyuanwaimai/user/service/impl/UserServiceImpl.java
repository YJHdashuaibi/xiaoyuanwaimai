package com.example.xiaoyuanwaimai.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.constant.StatusConstant;
import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.common.utils.PhoneMaskUtil;
import com.example.xiaoyuanwaimai.security.context.LoginUser;
import com.example.xiaoyuanwaimai.security.util.JwtUtil;
import com.example.xiaoyuanwaimai.user.dto.AddressRequest;
import com.example.xiaoyuanwaimai.user.dto.ChangePasswordRequest;
import com.example.xiaoyuanwaimai.user.dto.UpdateInfoRequest;
import com.example.xiaoyuanwaimai.user.entity.User;
import com.example.xiaoyuanwaimai.user.entity.UserAddress;
import com.example.xiaoyuanwaimai.user.mapper.UserAddressMapper;
import com.example.xiaoyuanwaimai.user.mapper.UserMapper;
import com.example.xiaoyuanwaimai.user.service.UserService;
import com.example.xiaoyuanwaimai.user.vo.AddressVO;
import com.example.xiaoyuanwaimai.user.vo.AuthVO;
import com.example.xiaoyuanwaimai.user.vo.UserInfoVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 * 用户服务实现（M01）
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final UserMapper userMapper;
    private final UserAddressMapper userAddressMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Override
    public AuthVO register(String phone, String password, String nickname, String role) {
        // 1. 手机号唯一（FR-01-01）
        Long exists = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getPhone, phone));
        if (exists != null && exists > 0) {
            throw new BizException(ResultCode.PHONE_EXISTS);
        }
        // 2. 角色仅允许 STUDENT/MERCHANT，ADMIN 不可自行注册（D-03）
        String finalRole = StringUtils.hasText(role) ? role : RoleConstant.STUDENT;
        if (!RoleConstant.STUDENT.equals(finalRole) && !RoleConstant.MERCHANT.equals(finalRole)) {
            throw new BizException(ResultCode.BAD_REQUEST, "注册角色仅支持 STUDENT 或 MERCHANT");
        }
        // 3. BCrypt 加密落库（NFR-04）
        User user = new User();
        user.setPhone(phone);
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(nickname);
        user.setRole(finalRole);
        user.setStatus(StatusConstant.ENABLED);
        userMapper.insert(user);
        // 4. 注册即登录：签发 JWT
        return buildAuthVO(user);
    }

    @Override
    public AuthVO login(String phone, String password) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getPhone, phone));
        // 统一提示避免账号枚举（1001）
        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            throw new BizException(ResultCode.LOGIN_FAILED);
        }
        // 账号状态校验（FR-09-02）
        if (Objects.equals(StatusConstant.DISABLED, user.getStatus())) {
            throw new BizException(ResultCode.ACCOUNT_BANNED);
        }
        return buildAuthVO(user);
    }

    @Override
    public UserInfoVO getUserInfo(Long userId) {
        User user = requireUser(userId);
        return UserInfoVO.builder()
                .id(user.getId())
                .phone(PhoneMaskUtil.mask(user.getPhone()))
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .role(user.getRole())
                .status(user.getStatus())
                .createTime(user.getCreateTime() == null ? null : user.getCreateTime().format(DT_FORMAT))
                .build();
    }

    @Override
    public void updateInfo(Long userId, UpdateInfoRequest request) {
        User update = new User();
        update.setId(userId);
        update.setNickname(request.getNickname());
        update.setAvatar(request.getAvatar());
        userMapper.updateById(update);
    }

    @Override
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = requireUser(userId);
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BizException(ResultCode.LOGIN_FAILED, "原密码错误");
        }
        User update = new User();
        update.setId(userId);
        update.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userMapper.updateById(update);
    }

    @Override
    public List<AddressVO> listAddress(Long userId) {
        List<UserAddress> list = userAddressMapper.selectList(
                new LambdaQueryWrapper<UserAddress>()
                        .eq(UserAddress::getUserId, userId)
                        .orderByDesc(UserAddress::getDefaultFlag)
                        .orderByDesc(UserAddress::getId));
        return list.stream().map(this::toAddressVO).toList();
    }

    @Override
    @Transactional
    public AddressVO addAddress(Long userId, AddressRequest request) {
        Long count = userAddressMapper.selectCount(
                new LambdaQueryWrapper<UserAddress>().eq(UserAddress::getUserId, userId));
        // 首条地址或显式指定默认 → 置为默认，其余默认置 0（同用户仅一个默认）
        boolean isDefault = (count == null || count == 0) || Objects.equals(1, request.getDefaultFlag());
        if (isDefault) {
            clearDefault(userId);
        }
        UserAddress address = new UserAddress();
        address.setUserId(userId);
        address.setReceiverName(request.getReceiverName());
        address.setReceiverPhone(request.getReceiverPhone());
        address.setDetail(request.getDetail());
        address.setDefaultFlag(isDefault ? 1 : 0);
        userAddressMapper.insert(address);
        return toAddressVO(address);
    }

    @Override
    @Transactional
    public AddressVO updateAddress(Long userId, Long addressId, AddressRequest request) {
        UserAddress address = requireOwnAddress(userId, addressId);
        UserAddress update = new UserAddress();
        update.setId(addressId);
        if (StringUtils.hasText(request.getReceiverName())) {
            update.setReceiverName(request.getReceiverName());
        }
        if (StringUtils.hasText(request.getReceiverPhone())) {
            update.setReceiverPhone(request.getReceiverPhone());
        }
        if (StringUtils.hasText(request.getDetail())) {
            update.setDetail(request.getDetail());
        }
        Integer flag = request.getDefaultFlag();
        if (Objects.equals(1, flag) && !Objects.equals(1, address.getDefaultFlag())) {
            clearDefault(userId);
            update.setDefaultFlag(1);
        } else if (Objects.equals(0, flag) && Objects.equals(1, address.getDefaultFlag())) {
            update.setDefaultFlag(0);
        }
        userAddressMapper.updateById(update);
        return toAddressVO(requireOwnAddress(userId, addressId));
    }

    @Override
    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        UserAddress address = requireOwnAddress(userId, addressId);
        userAddressMapper.deleteById(addressId);
        // 默认地址被删时自动指定最近地址为默认
        if (Objects.equals(1, address.getDefaultFlag())) {
            UserAddress latest = userAddressMapper.selectOne(
                    new LambdaQueryWrapper<UserAddress>()
                            .eq(UserAddress::getUserId, userId)
                            .orderByDesc(UserAddress::getId)
                            .last("LIMIT 1"));
            if (latest != null) {
                userAddressMapper.update(null, new LambdaUpdateWrapper<UserAddress>()
                        .eq(UserAddress::getId, latest.getId())
                        .set(UserAddress::getDefaultFlag, 1));
            }
        }
    }

    @Override
    @Transactional
    public void setDefaultAddress(Long userId, Long addressId) {
        requireOwnAddress(userId, addressId);
        clearDefault(userId);
        userAddressMapper.update(null, new LambdaUpdateWrapper<UserAddress>()
                .eq(UserAddress::getId, addressId)
                .set(UserAddress::getDefaultFlag, 1));
    }

    // ==================== 私有辅助 ====================

    private AuthVO buildAuthVO(User user) {
        LoginUser loginUser = new LoginUser(user.getId(), user.getNickname(), user.getRole());
        return AuthVO.builder()
                .userId(user.getId())
                .token(jwtUtil.generateToken(loginUser))
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .role(user.getRole())
                .build();
    }

    private User requireUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    /** 校验地址归属，非法返回 1505 无权操作 */
    private UserAddress requireOwnAddress(Long userId, Long addressId) {
        UserAddress address = userAddressMapper.selectById(addressId);
        if (address == null) {
            throw new BizException(ResultCode.NOT_FOUND, "收货地址不存在");
        }
        if (!Objects.equals(address.getUserId(), userId)) {
            throw new BizException(ResultCode.ORDER_NO_PERMISSION, "无权操作该地址");
        }
        return address;
    }

    /** 将该用户所有地址默认标志置 0 */
    private void clearDefault(Long userId) {
        userAddressMapper.update(null, new LambdaUpdateWrapper<UserAddress>()
                .eq(UserAddress::getUserId, userId)
                .set(UserAddress::getDefaultFlag, 0));
    }

    private AddressVO toAddressVO(UserAddress address) {
        return AddressVO.builder()
                .id(address.getId())
                .receiverName(address.getReceiverName())
                .receiverPhone(PhoneMaskUtil.mask(address.getReceiverPhone()))
                .detail(address.getDetail())
                .defaultFlag(address.getDefaultFlag())
                .build();
    }
}
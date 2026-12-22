package com.example.xiaoyuanwaimai.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.xiaoyuanwaimai.user.entity.UserAddress;
import org.apache.ibatis.annotations.Mapper;

/**
 * 收货地址映射器
 */
@Mapper
public interface UserAddressMapper extends BaseMapper<UserAddress> {
}
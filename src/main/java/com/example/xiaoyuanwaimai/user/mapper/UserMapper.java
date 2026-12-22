package com.example.xiaoyuanwaimai.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.xiaoyuanwaimai.user.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户映射器（NFR-14 分层，BaseMapper 提供通用 CRUD）
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}
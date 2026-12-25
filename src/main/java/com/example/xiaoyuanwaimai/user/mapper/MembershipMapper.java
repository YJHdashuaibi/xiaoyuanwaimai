package com.example.xiaoyuanwaimai.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.xiaoyuanwaimai.user.entity.Membership;
import org.apache.ibatis.annotations.Mapper;

/**
 * 会员记录 Mapper（B-10）
 */
@Mapper
public interface MembershipMapper extends BaseMapper<Membership> {
}
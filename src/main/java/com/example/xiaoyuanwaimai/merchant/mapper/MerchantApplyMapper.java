package com.example.xiaoyuanwaimai.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.xiaoyuanwaimai.merchant.entity.MerchantApply;
import org.apache.ibatis.annotations.Mapper;

/**
 * 入驻申请映射器（NFR-14 分层，BaseMapper 提供通用 CRUD）
 */
@Mapper
public interface MerchantApplyMapper extends BaseMapper<MerchantApply> {
}
package com.example.xiaoyuanwaimai.shop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.xiaoyuanwaimai.shop.entity.Shop;
import org.apache.ibatis.annotations.Mapper;

/**
 * 店铺映射器（BaseMapper 提供通用 CRUD）
 */
@Mapper
public interface ShopMapper extends BaseMapper<Shop> {
}
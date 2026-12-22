package com.example.xiaoyuanwaimai.menu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.xiaoyuanwaimai.menu.entity.MenuCategory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 菜品分类映射器（NFR-14 分层，BaseMapper 提供通用 CRUD）
 */
@Mapper
public interface MenuCategoryMapper extends BaseMapper<MenuCategory> {
}
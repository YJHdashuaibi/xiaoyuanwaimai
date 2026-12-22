package com.example.xiaoyuanwaimai.market.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 菜单分类（含菜品集合）VO（接口设计文档 §4.8 商家菜单响应）
 */
@Data
@Builder
public class CategoryDishesVO {

    /** 分类 id */
    private Long id;

    /** 分类名 */
    private String name;

    /** 该分类下上架菜品 */
    private List<DishMenuVO> dishes;
}
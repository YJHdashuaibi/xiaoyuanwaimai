package com.example.xiaoyuanwaimai.menu.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 菜品分类 VO（接口设计文档 §4.7 分类列表/新增响应）
 * 新增返回 { id }，列表返回 { id, name, sortOrder }
 */
@Data
@Builder
public class CategoryVO {

    private Long id;

    private String name;

    private Integer sortOrder;
}
package com.example.xiaoyuanwaimai.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 菜品分类表单（接口设计文档 §4.7 POST/PUT /api/merchant/menu/category）
 * name 必填；sortOrder 可选（值小在前，FR-04-01）
 */
@Data
public class CategoryForm {

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 30, message = "分类名称不能超过30字")
    private String name;

    /** 排序权重，值小在前 */
    private Integer sortOrder;
}
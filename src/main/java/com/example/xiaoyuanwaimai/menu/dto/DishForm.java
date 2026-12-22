package com.example.xiaoyuanwaimai.menu.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 菜品表单（接口设计文档 §4.7 POST/PUT /api/merchant/menu/dish）
 * 约定与 ShopUpdateForm 一致：全字段可空；POST 新增时 name/price 必填由 Service 层校验，
 * PUT 修改不传字段保持原值（部分更新）
 */
@Data
public class DishForm {

    /** 分类 id，可空=未分类 */
    private Long categoryId;

    @Size(max = 50, message = "菜品名称不能超过50字")
    private String name;

    /** 图片 URL（先上传获取，D-14） */
    @Size(max = 255, message = "图片地址不合法")
    private String image;

    @Min(value = 0, message = "单价不能为负数")
    private Long price;

    @Size(max = 300, message = "菜品描述不能超过300字")
    private String description;

    @Size(max = 30, message = "口味标签不能超过30字")
    private String tag;

    /** 可售库存，缺省不限（FR-04-05） */
    @Min(value = 0, message = "库存不能为负数")
    private Integer stock;
}
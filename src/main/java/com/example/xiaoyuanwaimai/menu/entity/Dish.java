package com.example.xiaoyuanwaimai.menu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 菜品实体（数据库设计文档 §5.8 dish 表，M04）
 * status：1=上架 0=下架（FR-04-04）；删除统一替换为"下架"（FR-04-03）
 */
@Data
@TableName("dish")
public class Dish {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属店铺 → shop.id（数据隔离：仅本店可操作） */
    private Long shopId;

    /** 所属分类 → menu_category.id（可空=未分类） */
    private Long categoryId;

    /** 菜品名称 */
    private String name;

    /** 菜品图片 URL（先上传获取，D-14） */
    private String image;

    /** 单价（分，FR-04-02） */
    private Long price;

    /** 菜品描述 */
    private String description;

    /** 口味标签（如"微辣/不辣"） */
    private String tag;

    /** 限购/库存（NULL=不限，FR-04-05 预留） */
    private Integer stock;

    /** 1=上架 0=下架（FR-04-04） */
    private Integer status;

    /** 月售（冗余聚合） */
    private Integer monthSales;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
package com.example.xiaoyuanwaimai.menu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 菜品分类实体（数据库设计文档 §5.7 menu_category 表，M04）
 * FR-04-01：商家可新增/修改/删除菜品分类并排序（sortOrder 值小在前）
 */
@Data
@TableName("menu_category")
public class MenuCategory {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属店铺 → shop.id（数据隔离：仅本店可操作） */
    private Long shopId;

    /** 分类名 */
    private String name;

    /** 排序权重，值小在前 */
    private Integer sortOrder;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
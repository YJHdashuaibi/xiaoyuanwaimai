package com.example.xiaoyuanwaimai.menu.service;

import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.menu.dto.CategoryForm;
import com.example.xiaoyuanwaimai.menu.dto.DishForm;
import com.example.xiaoyuanwaimai.menu.dto.DishStatusRequest;
import com.example.xiaoyuanwaimai.menu.vo.CategoryVO;
import com.example.xiaoyuanwaimai.menu.vo.DishVO;

import java.util.List;

/**
 * 菜单服务（M04，接口清单 26~33）
 * 商家操作自己店铺的菜品分类与菜品（shop_id 数据隔离，身份取自登录上下文）
 */
public interface MenuService {

    /** 店铺菜品分类列表（接口清单 26）：按 sortOrder 升序（值小在前） */
    List<CategoryVO> listCategories(Long merchantUserId);

    /** 新增菜品分类（接口清单 27）：返回新分类 id */
    CategoryVO createCategory(Long merchantUserId, CategoryForm form);

    /** 修改菜品分类（接口清单 28） */
    void updateCategory(Long merchantUserId, Long categoryId, CategoryForm form);

    /** 删除菜品分类（接口清单 29）：分类下存在未删除菜品返回 1303 */
    void deleteCategory(Long merchantUserId, Long categoryId);

    /** 店铺菜品列表（接口清单 30）：categoryId 可选筛分页 */
    PageResult<DishVO> pageDishes(Long merchantUserId, Long categoryId, int page, int size);

    /** 新增菜品（接口清单 31）：返回新菜品 id */
    DishVO createDish(Long merchantUserId, DishForm form);

    /** 修改菜品（接口清单 32）：部分更新，不传字段保持原值 */
    void updateDish(Long merchantUserId, Long dishId, DishForm form);

    /** 菜品上下架（接口清单 33，FR-04-04）：返回切换后状态 */
    DishVO changeDishStatus(Long merchantUserId, Long dishId, DishStatusRequest request);
}
package com.example.xiaoyuanwaimai.menu.controller;

import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.menu.dto.CategoryForm;
import com.example.xiaoyuanwaimai.menu.dto.DishForm;
import com.example.xiaoyuanwaimai.menu.dto.DishStatusRequest;
import com.example.xiaoyuanwaimai.menu.service.MenuService;
import com.example.xiaoyuanwaimai.menu.vo.CategoryVO;
import com.example.xiaoyuanwaimai.menu.vo.DishVO;
import com.example.xiaoyuanwaimai.security.annotation.RequireRole;
import com.example.xiaoyuanwaimai.security.context.LoginUser;
import com.example.xiaoyuanwaimai.security.context.LoginUserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商家菜单管理接口（M04，接口清单 26~33）
 * 身份一律取自 LoginUserContext，禁止信任前端 userId（AC-10）
 */
@RestController
@RequestMapping("/api/merchant/menu")
@RequiredArgsConstructor
@RequireRole(RoleConstant.MERCHANT)
public class MenuController {

    private final MenuService menuService;

    /** 店铺菜品分类列表（接口清单 26） */
    @GetMapping("/category")
    public Result<List<CategoryVO>> categories() {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(menuService.listCategories(loginUser.getUserId()));
    }

    /** 新增菜品分类（接口清单 27） */
    @PostMapping("/category")
    public Result<CategoryVO> createCategory(@Valid @RequestBody CategoryForm form) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(menuService.createCategory(loginUser.getUserId(), form));
    }

    /** 修改菜品分类（接口清单 28） */
    @PutMapping("/category/{id}")
    public Result<Void> updateCategory(@PathVariable("id") Long id, @Valid @RequestBody CategoryForm form) {
        LoginUser loginUser = LoginUserContext.require();
        menuService.updateCategory(loginUser.getUserId(), id, form);
        return Result.success(null);
    }

    /** 删除菜品分类（接口清单 29），分类下有菜品返回 1303 */
    @DeleteMapping("/category/{id}")
    public Result<Void> deleteCategory(@PathVariable("id") Long id) {
        LoginUser loginUser = LoginUserContext.require();
        menuService.deleteCategory(loginUser.getUserId(), id);
        return Result.success(null);
    }

    /** 店铺菜品列表（接口清单 30）：categoryId 可选分页 */
    @GetMapping("/dish")
    public Result<PageResult<DishVO>> dishes(@RequestParam(value = "categoryId", required = false) Long categoryId,
                                             @RequestParam(value = "page", required = false, defaultValue = "1") int page,
                                             @RequestParam(value = "size", required = false, defaultValue = "10") int size) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(menuService.pageDishes(loginUser.getUserId(), categoryId, page, size));
    }

    /** 新增菜品（接口清单 31） */
    @PostMapping("/dish")
    public Result<DishVO> createDish(@Valid @RequestBody DishForm form) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(menuService.createDish(loginUser.getUserId(), form));
    }

    /** 修改菜品（接口清单 32）：部分更新 */
    @PutMapping("/dish/{id}")
    public Result<Void> updateDish(@PathVariable("id") Long id, @Valid @RequestBody DishForm form) {
        LoginUser loginUser = LoginUserContext.require();
        menuService.updateDish(loginUser.getUserId(), id, form);
        return Result.success(null);
    }

    /** 菜品上下架（接口清单 33，FR-04-04） */
    @PutMapping("/dish/{id}/status")
    public Result<DishVO> changeStatus(@PathVariable("id") Long id, @Valid @RequestBody DishStatusRequest request) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(menuService.changeDishStatus(loginUser.getUserId(), id, request));
    }
}
package com.example.xiaoyuanwaimai.menu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.xiaoyuanwaimai.common.constant.StatusConstant;
import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.menu.dto.CategoryForm;
import com.example.xiaoyuanwaimai.menu.dto.DishForm;
import com.example.xiaoyuanwaimai.menu.dto.DishStatusRequest;
import com.example.xiaoyuanwaimai.menu.entity.Dish;
import com.example.xiaoyuanwaimai.menu.entity.MenuCategory;
import com.example.xiaoyuanwaimai.menu.mapper.DishMapper;
import com.example.xiaoyuanwaimai.menu.mapper.MenuCategoryMapper;
import com.example.xiaoyuanwaimai.menu.service.MenuService;
import com.example.xiaoyuanwaimai.menu.vo.CategoryVO;
import com.example.xiaoyuanwaimai.menu.vo.DishVO;
import com.example.xiaoyuanwaimai.shop.entity.Shop;
import com.example.xiaoyuanwaimai.shop.mapper.ShopMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 菜单服务实现（M04）
 * 数据隔离：所有操作均按 shop_id 归属校验，商家只能操作自己的店铺菜单（AC-10）
 */
@Service
@RequiredArgsConstructor
public class MenuServiceImpl implements MenuService {

    private static final int MAX_SIZE = 100;

    private final MenuCategoryMapper categoryMapper;
    private final DishMapper dishMapper;
    private final ShopMapper shopMapper;

    @Override
    @Transactional(readOnly = true)
    public List<CategoryVO> listCategories(Long merchantUserId) {
        Shop shop = requireShop(merchantUserId);
        return categoryMapper.selectList(new LambdaQueryWrapper<MenuCategory>()
                        .eq(MenuCategory::getShopId, shop.getId())
                        .orderByAsc(MenuCategory::getSortOrder)
                        .orderByAsc(MenuCategory::getId))
                .stream()
                .map(c -> CategoryVO.builder()
                        .id(c.getId())
                        .name(c.getName())
                        .sortOrder(c.getSortOrder())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CategoryVO createCategory(Long merchantUserId, CategoryForm form) {
        Shop shop = requireShop(merchantUserId);
        MenuCategory category = new MenuCategory();
        category.setShopId(shop.getId());
        category.setName(form.getName());
        category.setSortOrder(form.getSortOrder() == null ? 0 : form.getSortOrder());
        categoryMapper.insert(category);
        return CategoryVO.builder().id(category.getId()).build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCategory(Long merchantUserId, Long categoryId, CategoryForm form) {
        Shop shop = requireShop(merchantUserId);
        MenuCategory category = requireCategory(shop.getId(), categoryId);
        category.setName(form.getName());
        if (form.getSortOrder() != null) {
            category.setSortOrder(form.getSortOrder());
        }
        categoryMapper.updateById(category);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCategory(Long merchantUserId, Long categoryId) {
        Shop shop = requireShop(merchantUserId);
        MenuCategory category = requireCategory(shop.getId(), categoryId);
        Long dishCount = dishMapper.selectCount(new LambdaQueryWrapper<Dish>()
                .eq(Dish::getShopId, shop.getId())
                .eq(Dish::getCategoryId, categoryId));
        if (dishCount != null && dishCount > 0) {
            throw new BizException(ResultCode.CATEGORY_HAS_DISH);
        }
        // 逻辑删除替换物理删除（D-10）
        categoryMapper.deleteById(categoryId);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<DishVO> pageDishes(Long merchantUserId, Long categoryId, int page, int size) {
        Shop shop = requireShop(merchantUserId);
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(Math.min(size, MAX_SIZE), 1), MAX_SIZE);
        LambdaQueryWrapper<Dish> wrapper = new LambdaQueryWrapper<Dish>()
                .eq(Dish::getShopId, shop.getId());
        if (categoryId != null) {
            // 分类必须存在且属于本店（1301），防止跨店传参
            requireCategory(shop.getId(), categoryId);
            wrapper.eq(Dish::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(Dish::getId);
        Page<Dish> p = dishMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<DishVO> records = p.getRecords().stream()
                .map(this::toDishVO)
                .collect(Collectors.toList());
        return new PageResult<>(p.getTotal(), safePage, safeSize, records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DishVO createDish(Long merchantUserId, DishForm form) {
        Shop shop = requireShop(merchantUserId);
        // 必填校验下沉到 Service 层（DTO 全字段可空以支持 PUT 部分更新，与接口文档 §4.7 约定一致）
        if (!StringUtils.hasText(form.getName())) {
            throw new BizException(ResultCode.BAD_REQUEST, "菜品名称不能为空");
        }
        if (form.getPrice() == null) {
            throw new BizException(ResultCode.BAD_REQUEST, "单价不能为空");
        }
        if (form.getCategoryId() != null) {
            requireCategory(shop.getId(), form.getCategoryId());
        }
        Dish dish = new Dish();
        dish.setShopId(shop.getId());
        dish.setCategoryId(form.getCategoryId());
        dish.setName(form.getName());
        dish.setImage(form.getImage());
        dish.setPrice(form.getPrice());
        dish.setDescription(form.getDescription());
        dish.setTag(form.getTag());
        dish.setStock(form.getStock());
        dish.setStatus(StatusConstant.ENABLED);
        dish.setMonthSales(0);
        dishMapper.insert(dish);
        return DishVO.builder().id(dish.getId()).build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDish(Long merchantUserId, Long dishId, DishForm form) {
        Shop shop = requireShop(merchantUserId);
        Dish dish = requireDish(shop.getId(), dishId);
        if (form.getCategoryId() != null) {
            requireCategory(shop.getId(), form.getCategoryId());
            dish.setCategoryId(form.getCategoryId());
        }
        if (StringUtils.hasText(form.getName())) {
            dish.setName(form.getName());
        }
        if (form.getImage() != null) {
            dish.setImage(form.getImage());
        }
        if (form.getPrice() != null) {
            dish.setPrice(form.getPrice());
        }
        if (form.getDescription() != null) {
            dish.setDescription(form.getDescription());
        }
        if (form.getTag() != null) {
            dish.setTag(form.getTag());
        }
        if (form.getStock() != null) {
            dish.setStock(form.getStock());
        }
        dishMapper.updateById(dish);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DishVO changeDishStatus(Long merchantUserId, Long dishId, DishStatusRequest request) {
        Shop shop = requireShop(merchantUserId);
        Dish dish = requireDish(shop.getId(), dishId);
        dish.setStatus(request.getStatus());
        dishMapper.updateById(dish);
        return DishVO.builder()
                .id(dish.getId())
                .status(request.getStatus())
                .build();
    }

    // ==================== 辅助 ====================

    private DishVO toDishVO(Dish d) {
        return DishVO.builder()
                .id(d.getId())
                .categoryId(d.getCategoryId())
                .name(d.getName())
                .image(d.getImage())
                .price(d.getPrice())
                .description(d.getDescription())
                .tag(d.getTag())
                .status(d.getStatus())
                .stock(d.getStock())
                .monthSales(d.getMonthSales())
                .build();
    }

    /** 通过经营者账号定位店铺，不存在则 1201（uk_shop_merchant_user：一个商家一张店） */
    private Shop requireShop(Long merchantUserId) {
        Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getMerchantUserId, merchantUserId));
        if (shop == null) {
            throw new BizException(ResultCode.SHOP_NOT_FOUND);
        }
        return shop;
    }

    /** 按 shopId+id 定位分类，跨店或无记录则 1301 */
    private MenuCategory requireCategory(Long shopId, Long categoryId) {
        MenuCategory category = categoryMapper.selectById(categoryId);
        if (category == null || !shopId.equals(category.getShopId())) {
            throw new BizException(ResultCode.CATEGORY_NOT_FOUND);
        }
        return category;
    }

    /** 按 shopId+id 定位菜品，跨店或无记录则 1302 */
    private Dish requireDish(Long shopId, Long dishId) {
        Dish dish = dishMapper.selectById(dishId);
        if (dish == null || !shopId.equals(dish.getShopId())) {
            throw new BizException(ResultCode.DISH_NOT_FOUND);
        }
        return dish;
    }
}
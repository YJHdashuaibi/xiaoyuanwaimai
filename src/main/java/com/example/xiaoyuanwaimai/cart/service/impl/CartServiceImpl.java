package com.example.xiaoyuanwaimai.cart.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.xiaoyuanwaimai.cart.dto.AddCartItemForm;
import com.example.xiaoyuanwaimai.cart.dto.UpdateCartQuantityForm;
import com.example.xiaoyuanwaimai.cart.entity.CartItem;
import com.example.xiaoyuanwaimai.cart.mapper.CartItemMapper;
import com.example.xiaoyuanwaimai.cart.service.CartService;
import com.example.xiaoyuanwaimai.cart.vo.AddCartItemResultVO;
import com.example.xiaoyuanwaimai.cart.vo.CartGroupVO;
import com.example.xiaoyuanwaimai.cart.vo.CartItemVO;
import com.example.xiaoyuanwaimai.common.constant.StatusConstant;
import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.menu.entity.Dish;
import com.example.xiaoyuanwaimai.menu.mapper.DishMapper;
import com.example.xiaoyuanwaimai.shop.entity.Shop;
import com.example.xiaoyuanwaimai.shop.mapper.ShopMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 购物车服务实现（M06，接口清单 38~42；D-15 服务端存储）
 * 身份 userId 由 Controller 从 LoginUserContext 注入，禁止信任前端传参（AC-10）
 */
@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartItemMapper cartItemMapper;
    private final DishMapper dishMapper;
    private final ShopMapper shopMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AddCartItemResultVO addCartItem(Long userId, AddCartItemForm form) {
        // 1. 菜品在架可售（FR-06-01，1302）
        Dish dish = dishMapper.selectById(form.getDishId());
        if (dish == null || !StatusConstant.ENABLED.equals(dish.getStatus())) {
            throw new BizException(ResultCode.DISH_NOT_FOUND);
        }
        // 2. 店铺不在购物车可展示范围则拒收？—— 购物车仅承接下单入口，加入时约束菜品可售即可，店铺状态在下单时校验（§4.10）
        Shop shop = shopMapper.selectById(dish.getShopId());
        if (shop == null) {
            throw new BizException(ResultCode.SHOP_NOT_FOUND);
        }
        // 3. 同一菜品自动累加（uk_cart_user_dish 保证，FR-06-01，D-15）
        CartItem existing = cartItemMapper.selectOne(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .eq(CartItem::getDishId, dish.getId()));
        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + form.getQuantity());
            existing.setDishPrice(dish.getPrice());
            cartItemMapper.updateById(existing);
            return toAddResult(existing);
        }
        // 4. 首次加入：冗余快照菜品名/图/价（数据库设计文档 §5.9）
        CartItem item = new CartItem();
        item.setUserId(userId);
        item.setShopId(dish.getShopId());
        item.setDishId(dish.getId());
        item.setDishName(dish.getName());
        item.setDishImage(dish.getImage());
        item.setDishPrice(dish.getPrice());
        item.setQuantity(form.getQuantity());
        try {
            cartItemMapper.insert(item);
        } catch (DuplicateKeyException e) {
            // 并发重复加购：兜底走累加分支（uk_cart_user_dish）
            CartItem raced = cartItemMapper.selectOne(new LambdaQueryWrapper<CartItem>()
                    .eq(CartItem::getUserId, userId)
                    .eq(CartItem::getDishId, dish.getId()));
            if (raced != null) {
                raced.setQuantity(raced.getQuantity() + form.getQuantity());
                raced.setDishPrice(dish.getPrice());
                cartItemMapper.updateById(raced);
                return toAddResult(raced);
            }
            throw e;
        }
        return toAddResult(item);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CartGroupVO> listMyCart(Long userId) {
        List<CartItem> items = cartItemMapper.selectList(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .orderByAsc(CartItem::getShopId)
                .orderByAsc(CartItem::getId));
        if (items.isEmpty()) {
            return List.of();
        }
        // 一次取店铺名，按 shop_id 分组（数据库设计文档 §5.9：同一用户跨店购物车按店分组）
        Set<Long> shopIds = items.stream().map(CartItem::getShopId).collect(Collectors.toSet());
        Map<Long, Shop> shopMap = shopIds.isEmpty() ? Map.of() :
                shopMapper.selectByIds(shopIds).stream()
                        .collect(Collectors.toMap(Shop::getId, Function.identity()));
        Map<Long, List<CartItem>> grouped = items.stream()
                .collect(Collectors.groupingBy(CartItem::getShopId));
        List<CartGroupVO> groups = new ArrayList<>();
        grouped.forEach((shopId, groupItems) -> {
            CartGroupVO group = new CartGroupVO();
            group.setShopId(shopId);
            Shop shop = shopMap.get(shopId);
            group.setShopName(shop == null ? null : shop.getName());
            group.setItems(groupItems.stream().map(this::toItemVO).collect(Collectors.toList()));
            groups.add(group);
        });
        return groups;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateQuantity(Long userId, Long itemId, UpdateCartQuantityForm form) {
        CartItem item = requireOwnItem(userId, itemId);
        item.setQuantity(form.getQuantity());
        cartItemMapper.updateById(item);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeCartItem(Long userId, Long itemId) {
        CartItem item = requireOwnItem(userId, itemId);
        // cart_item 无 deleted 字段（数据库设计文档 §5.9），物理删除
        cartItemMapper.deleteById(item.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearCart(Long userId) {
        // 清空当前用户全部条目；无条目时也返回成功（幂等，FR-06-02）
        cartItemMapper.delete(new LambdaQueryWrapper<CartItem>().eq(CartItem::getUserId, userId));
    }

    /** 校验购物车条目存在且属于当前用户，否则 1401（防水平越权，AC-10） */
    private CartItem requireOwnItem(Long userId, Long itemId) {
        CartItem item = cartItemMapper.selectById(itemId);
        if (item == null || !item.getUserId().equals(userId)) {
            throw new BizException(ResultCode.CART_ITEM_NOT_FOUND);
        }
        return item;
    }

    private AddCartItemResultVO toAddResult(CartItem item) {
        AddCartItemResultVO vo = new AddCartItemResultVO();
        vo.setId(item.getId());
        vo.setQuantity(item.getQuantity());
        return vo;
    }

    private CartItemVO toItemVO(CartItem item) {
        CartItemVO vo = new CartItemVO();
        vo.setId(item.getId());
        vo.setDishId(item.getDishId());
        vo.setDishName(item.getDishName());
        vo.setDishImage(item.getDishImage());
        vo.setDishPrice(item.getDishPrice());
        vo.setQuantity(item.getQuantity());
        return vo;
    }
}
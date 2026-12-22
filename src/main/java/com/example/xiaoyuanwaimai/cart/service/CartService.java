package com.example.xiaoyuanwaimai.cart.service;

import com.example.xiaoyuanwaimai.cart.dto.AddCartItemForm;
import com.example.xiaoyuanwaimai.cart.dto.UpdateCartQuantityForm;
import com.example.xiaoyuanwaimai.cart.vo.AddCartItemResultVO;
import com.example.xiaoyuanwaimai.cart.vo.CartGroupVO;

import java.util.List;

/**
 * 购物车服务（M06，接口清单 38~42；D-15 服务端存储）
 * 身份 userId 一律由调用方从 LoginUserContext 注入，禁止信任前端传参（AC-10）
 */
public interface CartService {

    /** 我的购物车（接口清单 38）：按店铺分组返回，空缺店铺名加载 */
    List<CartGroupVO> listMyCart(Long userId);

    /** 加入购物车（接口清单 39）：同一菜品重复添加自动累加，返回条目 id 与累加后数量 */
    AddCartItemResultVO addCartItem(Long userId, AddCartItemForm form);

    /** 修改购物车数量（接口清单 40）：quantity≥1，条目不存在或非本人返回 1401 */
    void updateQuantity(Long userId, Long itemId, UpdateCartQuantityForm form);

    /** 删除购物车条目（接口清单 41）：条目不存在或非本人返回 1401 */
    void removeCartItem(Long userId, Long itemId);

    /** 清空购物车（接口清单 42）：幂等，无条目也返回成功 */
    void clearCart(Long userId);
}
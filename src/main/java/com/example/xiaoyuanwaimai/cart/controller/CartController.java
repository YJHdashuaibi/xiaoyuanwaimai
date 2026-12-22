package com.example.xiaoyuanwaimai.cart.controller;

import com.example.xiaoyuanwaimai.cart.dto.AddCartItemForm;
import com.example.xiaoyuanwaimai.cart.dto.UpdateCartQuantityForm;
import com.example.xiaoyuanwaimai.cart.service.CartService;
import com.example.xiaoyuanwaimai.cart.vo.AddCartItemResultVO;
import com.example.xiaoyuanwaimai.cart.vo.CartGroupVO;
import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.result.Result;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学生购物车接口（M06，接口清单 38~42）
 * 身份一律取自 LoginUserContext，禁止信任前端 userId（AC-10）
 */
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
@RequireRole(RoleConstant.STUDENT)
public class CartController {

    private final CartService cartService;

    /** 我的购物车（接口清单 38）：按店铺分组返回 */
    @GetMapping
    public Result<List<CartGroupVO>> myCart() {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(cartService.listMyCart(loginUser.getUserId()));
    }

    /** 加入购物车（接口清单 39）：同一菜品重复添加自动累加 */
    @PostMapping("/item")
    public Result<AddCartItemResultVO> addItem(@Valid @RequestBody AddCartItemForm form) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(cartService.addCartItem(loginUser.getUserId(), form));
    }

    /** 修改购物车数量（接口清单 40）：quantity≥1 */
    @PutMapping("/item/{id}")
    public Result<Void> updateQuantity(@PathVariable("id") Long id, @Valid @RequestBody UpdateCartQuantityForm form) {
        LoginUser loginUser = LoginUserContext.require();
        cartService.updateQuantity(loginUser.getUserId(), id, form);
        return Result.success(null);
    }

    /** 删除购物车条目（接口清单 41） */
    @DeleteMapping("/item/{id}")
    public Result<Void> removeItem(@PathVariable("id") Long id) {
        LoginUser loginUser = LoginUserContext.require();
        cartService.removeCartItem(loginUser.getUserId(), id);
        return Result.success(null);
    }

    /** 清空购物车（接口清单 42，FR-06-02）：幂等 */
    @DeleteMapping
    public Result<Void> clearCart() {
        LoginUser loginUser = LoginUserContext.require();
        cartService.clearCart(loginUser.getUserId());
        return Result.success(null);
    }
}
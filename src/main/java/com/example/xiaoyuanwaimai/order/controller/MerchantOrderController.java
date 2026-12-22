package com.example.xiaoyuanwaimai.order.controller;

import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.order.service.MerchantOrderService;
import com.example.xiaoyuanwaimai.order.vo.DeliverResultVO;
import com.example.xiaoyuanwaimai.order.vo.MerchantOrderVO;
import com.example.xiaoyuanwaimai.order.vo.OrderDetailVO;
import com.example.xiaoyuanwaimai.order.vo.OrderStatusVO;
import com.example.xiaoyuanwaimai.order.vo.StatisticsVO;
import com.example.xiaoyuanwaimai.security.annotation.RequireRole;
import com.example.xiaoyuanwaimai.security.context.LoginUser;
import com.example.xiaoyuanwaimai.security.context.LoginUserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商家订单接口（M07，接口清单 49~53）
 * 数据隔离：本店订单校验在 Service 完成，越权返回 1505（AC-10）
 */
@RestController
@RequestMapping("/api/merchant/order")
@RequiredArgsConstructor
@RequireRole(RoleConstant.MERCHANT)
public class MerchantOrderController {

    private final MerchantOrderService merchantOrderService;

    /** 本店订单列表（接口清单 49，FR-07-05）：status 可选 NEW/PROCESSING/COMPLETED/CANCELLED */
    @GetMapping("/list")
    public Result<PageResult<MerchantOrderVO>> list(@RequestParam(value = "status", required = false) String status,
                                                    @RequestParam(value = "page", required = false, defaultValue = "1") int page,
                                                    @RequestParam(value = "size", required = false, defaultValue = "10") int size) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(merchantOrderService.pageShopOrders(loginUser.getUserId(), status, page, size));
    }

    /** 本店订单详情（接口清单 50） */
    @GetMapping("/{id}")
    public Result<OrderDetailVO> detail(@PathVariable("id") Long id) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(merchantOrderService.getShopOrderDetail(loginUser.getUserId(), id));
    }

    /** 接单（接口清单 51，FR-07-03）：待接单 → 制作中 */
    @PostMapping("/{id}/accept")
    public Result<OrderStatusVO> accept(@PathVariable("id") Long id) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(merchantOrderService.acceptOrder(loginUser.getUserId(), id));
    }

    /** 出餐/配送（接口清单 52，FR-07-03）：制作中 → 配送中 */
    @PostMapping("/{id}/deliver")
    public Result<DeliverResultVO> deliver(@PathVariable("id") Long id) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(merchantOrderService.deliverOrder(loginUser.getUserId(), id));
    }

    /** 今日营业统计（接口清单 53，FR-07-06） */
    @GetMapping("/statistics")
    public Result<StatisticsVO> statistics() {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(merchantOrderService.statistics(loginUser.getUserId()));
    }
}
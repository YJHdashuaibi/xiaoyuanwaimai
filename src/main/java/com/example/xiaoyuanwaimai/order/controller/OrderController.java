package com.example.xiaoyuanwaimai.order.controller;

import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.order.dto.SubmitOrderForm;
import com.example.xiaoyuanwaimai.order.service.OrderService;
import com.example.xiaoyuanwaimai.order.vo.OrderDetailVO;
import com.example.xiaoyuanwaimai.order.vo.OrderListVO;
import com.example.xiaoyuanwaimai.order.vo.OrderStatusVO;
import com.example.xiaoyuanwaimai.order.vo.OrderSubmitResultVO;
import com.example.xiaoyuanwaimai.order.vo.OrderSubmitVO;
import com.example.xiaoyuanwaimai.security.annotation.RequireRole;
import com.example.xiaoyuanwaimai.security.context.LoginUser;
import com.example.xiaoyuanwaimai.security.context.LoginUserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生下单/订单接口（M06 接口清单 43，M07 接口清单 45~48）
 * 幂等：orderNo 重复提交返回 1504 + data=原订单（FR-06-07，D-09，NFR-10）
 * 数据隔离：本人订单校验（AC-10）在 Service 完成，身份取自 LoginUserContext
 */
@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
@RequireRole(RoleConstant.STUDENT)
public class OrderController {

    private final OrderService orderService;

    /** 提交订单（接口清单 43，幂等） */
    @PostMapping("/submit")
    public Result<OrderSubmitVO> submit(@Valid @RequestBody SubmitOrderForm form) {
        LoginUser loginUser = LoginUserContext.require();
        OrderSubmitResultVO result = orderService.submitOrder(loginUser.getUserId(), form);
        if (result.isIdempotent()) {
            return Result.error(ResultCode.ORDER_IDEMPOTENT, ResultCode.ORDER_IDEMPOTENT.getMessage(),
                    result.getOrder());
        }
        return Result.success(result.getOrder());
    }

    /** 我的订单列表（接口清单 45，FR-07-05）：status 可选 PROCESSING/COMPLETED/CANCELLED */
    @GetMapping("/list")
    public Result<PageResult<OrderListVO>> list(@RequestParam(value = "status", required = false) String status,
                                                @RequestParam(value = "page", required = false, defaultValue = "1") int page,
                                                @RequestParam(value = "size", required = false, defaultValue = "10") int size) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(orderService.pageMyOrders(loginUser.getUserId(), status, page, size));
    }

    /** 订单详情（接口清单 46，FR-07-04）：含明细快照与状态时间线 */
    @GetMapping("/{id}")
    public Result<OrderDetailVO> detail(@PathVariable("id") Long id) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(orderService.getOrderDetail(loginUser.getUserId(), id));
    }

    /** 取消订单（接口清单 47，FR-06-06）：仅待支付/待接单可取消 */
    @PostMapping("/{id}/cancel")
    public Result<OrderStatusVO> cancel(@PathVariable("id") Long id) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(orderService.cancelOrder(loginUser.getUserId(), id));
    }

    /** 确认收货（接口清单 48，FR-07-02）：仅配送中可操作 */
    @PostMapping("/{id}/complete")
    public Result<OrderStatusVO> complete(@PathVariable("id") Long id) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(orderService.completeOrder(loginUser.getUserId(), id));
    }
}
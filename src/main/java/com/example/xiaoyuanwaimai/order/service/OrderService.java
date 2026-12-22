package com.example.xiaoyuanwaimai.order.service;

import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.order.dto.SubmitOrderForm;
import com.example.xiaoyuanwaimai.order.vo.OrderDetailVO;
import com.example.xiaoyuanwaimai.order.vo.OrderListVO;
import com.example.xiaoyuanwaimai.order.vo.OrderStatusVO;
import com.example.xiaoyuanwaimai.order.vo.OrderSubmitResultVO;

/**
 * 订单服务（M06，接口清单 43；M07 扩展，接口清单 45~48）
 * 下单校验顺序：幂等 → 店铺可下单 → 菜品在架可售 → 起送价（FR-06-03，§5.3 系统设计）
 */
public interface OrderService {

    /**
     * 提交订单（接口清单 43，FR-07-01，幂等）：
     * orderNo 已存在直接返回既有订单（result.idempotent=true，Controller 返回 1504 + data=原订单）
     */
    OrderSubmitResultVO submitOrder(Long userId, SubmitOrderForm form);

    /**
     * 我的订单列表（接口清单 45，FR-07-05）：
     * status 筛选：null=全部 / PROCESSING 进行中 / COMPLETED / CANCELLED，仅返回本人订单（AC-10）
     */
    PageResult<OrderListVO> pageMyOrders(Long userId, String status, int page, int size);

    /**
     * 订单详情（接口清单 46，FR-07-04）：本人订单 + 明细快照 + 状态时间线 statusLogs
     */
    OrderDetailVO getOrderDetail(Long userId, Long orderId);

    /**
     * 取消订单（接口清单 47，FR-06-06）：仅 PENDING_PAYMENT / PENDING_ACCEPT 可取消 → CANCELLED，
     * 已支付待接单取消时标记 cancelReason="用户取消"（模拟支付场景无需真实退款）
     */
    OrderStatusVO cancelOrder(Long userId, Long orderId);

    /**
     * 确认收货（接口清单 48，FR-07-02）：仅 DELIVERING 可操作 → COMPLETED
     */
    OrderStatusVO completeOrder(Long userId, Long orderId);
}
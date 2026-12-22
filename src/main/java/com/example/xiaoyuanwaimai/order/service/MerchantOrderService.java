package com.example.xiaoyuanwaimai.order.service;

import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.order.vo.DeliverResultVO;
import com.example.xiaoyuanwaimai.order.vo.MerchantOrderVO;
import com.example.xiaoyuanwaimai.order.vo.OrderDetailVO;
import com.example.xiaoyuanwaimai.order.vo.OrderStatusVO;
import com.example.xiaoyuanwaimai.order.vo.StatisticsVO;

/**
 * 商家订单服务（M07，接口清单 49~53）
 * 数据隔离：全部操作按 shop_id 归属校验，商家只能处理本店订单（AC-10）
 */
public interface MerchantOrderService {

    /**
     * 本店订单列表（接口清单 49，FR-07-05）：
     * status 筛选：null=全部 / NEW 待接单 / PROCESSING 进行中（制作中/配送中）/ COMPLETED / CANCELLED
     */
    PageResult<MerchantOrderVO> pageShopOrders(Long merchantUserId, String status, int page, int size);

    /** 本店订单详情（接口清单 50，结构同学生端订单详情），越权返回 1505 */
    OrderDetailVO getShopOrderDetail(Long merchantUserId, Long orderId);

    /** 接单（接口清单 51，FR-07-03）：仅 PENDING_ACCEPT → PREPARING，记录 acceptTime */
    OrderStatusVO acceptOrder(Long merchantUserId, Long orderId);

    /**
     * 出餐/配送（接口清单 52，FR-07-03）：仅 PREPARING → DELIVERING；
     * estimatedTime = SELF_DELIVERY 当前时间+预计送达时长；SELF_PICKUP 当前时间+出餐预估
     */
    DeliverResultVO deliverOrder(Long merchantUserId, Long orderId);

    /** 今日营业统计（接口清单 53，FR-07-06） */
    StatisticsVO statistics(Long merchantUserId);
}
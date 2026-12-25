package com.example.xiaoyuanwaimai.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.order.assembler.OrderAssembler;
import com.example.xiaoyuanwaimai.order.constant.DeliveryTypeConstant;
import com.example.xiaoyuanwaimai.order.constant.OrderActionConstant;
import com.example.xiaoyuanwaimai.order.constant.OrderOperatorConstant;
import com.example.xiaoyuanwaimai.order.constant.OrderQueryConstant;
import com.example.xiaoyuanwaimai.order.constant.OrderStateConstant;
import com.example.xiaoyuanwaimai.order.entity.OrderItem;
import com.example.xiaoyuanwaimai.order.entity.OrderStatusLog;
import com.example.xiaoyuanwaimai.order.entity.Orders;
import com.example.xiaoyuanwaimai.order.mapper.OrderItemMapper;
import com.example.xiaoyuanwaimai.order.mapper.OrderStatusLogMapper;
import com.example.xiaoyuanwaimai.order.mapper.OrdersMapper;
import com.example.xiaoyuanwaimai.order.service.MerchantOrderService;
import com.example.xiaoyuanwaimai.order.vo.DeliverResultVO;
import com.example.xiaoyuanwaimai.order.vo.MerchantOrderVO;
import com.example.xiaoyuanwaimai.order.vo.OrderDetailVO;
import com.example.xiaoyuanwaimai.order.vo.OrderStatusVO;
import com.example.xiaoyuanwaimai.order.vo.StatisticsVO;
import com.example.xiaoyuanwaimai.shop.entity.Shop;
import com.example.xiaoyuanwaimai.shop.mapper.ShopMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 商家订单服务实现（M07，接口清单 49~53）
 * 数据隔离：requireShop（1商家1店，D-04）+ shopId 归属校验，跨店操作一律 1505（AC-10）
 */
@Service
@RequiredArgsConstructor
public class MerchantOrderServiceImpl implements MerchantOrderService {

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 分页每页上限（接口设计文档 §1.4） */
    private static final int MAX_PAGE_SIZE = 100;

    /** 预计时长兜底（分钟）：店铺未配置预计送达时长时按默认 30 分钟（数据库设计文档 §5.6 默认值） */
    private static final int DEFAULT_ESTIMATED_MIN = 30;

    private final OrdersMapper ordersMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderStatusLogMapper orderStatusLogMapper;
    private final ShopMapper shopMapper;
    private final OrderAssembler orderAssembler;

    @Override
    @Transactional(readOnly = true)
    public PageResult<MerchantOrderVO> pageShopOrders(Long merchantUserId, String status, int page, int size) {
        Shop shop = requireShop(merchantUserId);
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<Orders>()
                .eq(Orders::getShopId, shop.getId());
        applyMerchantStatusFilter(wrapper, status);
        // 会员优先配送（B-10）：priority=1 会员订单置顶展示，同优先级内按下单时间倒序
        wrapper.orderByDesc(Orders::getPriority).orderByDesc(Orders::getCreateTime).orderByDesc(Orders::getId);
        Page<Orders> p = ordersMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        if (p.getRecords().isEmpty()) {
            return new PageResult<>(p.getTotal(), safePage, safeSize, List.of());
        }
        java.util.Map<Long, List<OrderItem>> itemMap = batchLoadItems(p.getRecords());
        List<MerchantOrderVO> records = p.getRecords().stream()
                .map(o -> orderAssembler.toMerchantListVO(o,
                        itemMap.getOrDefault(o.getId(), Collections.emptyList())))
                .collect(Collectors.toList());
        return new PageResult<>(p.getTotal(), safePage, safeSize, records);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderDetailVO getShopOrderDetail(Long merchantUserId, Long orderId) {
        Shop shop = requireShop(merchantUserId);
        Orders order = requireOrder(orderId, shop.getId());
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId).orderByAsc(OrderItem::getId));
        List<OrderStatusLog> logs = orderStatusLogMapper.selectList(new LambdaQueryWrapper<OrderStatusLog>()
                .eq(OrderStatusLog::getOrderId, orderId).orderByAsc(OrderStatusLog::getId));
        return orderAssembler.toDetailVO(order, shop, items, logs);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderStatusVO acceptOrder(Long merchantUserId, Long orderId) {
        Shop shop = requireShop(merchantUserId);
        Orders order = requireOrder(orderId, shop.getId());
        if (!OrderStateConstant.PENDING_ACCEPT.equals(order.getStatus())) {
            throw new BizException(ResultCode.ORDER_STATUS_ERROR);
        }
        // 乐观锁原子流转：仅当订单仍为 PENDING_ACCEPT 且 version 未变时生效（D-08，NFR-10）
        int rows = ordersMapper.compareAndSetStatus(orderId, OrderStateConstant.PENDING_ACCEPT,
                OrderStateConstant.PREPARING, order.getVersion());
        if (rows == 0) {
            throw new BizException(ResultCode.ORDER_STATUS_ERROR);
        }
        ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, orderId)
                .set(Orders::getAcceptTime, LocalDateTime.now()));
        writeStatusLog(orderId, OrderStateConstant.PENDING_ACCEPT, OrderStateConstant.PREPARING,
                OrderActionConstant.ACCEPT, OrderOperatorConstant.MERCHANT, merchantUserId, null);
        return OrderStatusVO.of(OrderStateConstant.PREPARING);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DeliverResultVO deliverOrder(Long merchantUserId, Long orderId) {
        Shop shop = requireShop(merchantUserId);
        Orders order = requireOrder(orderId, shop.getId());
        if (!OrderStateConstant.PREPARING.equals(order.getStatus())) {
            throw new BizException(ResultCode.ORDER_STATUS_ERROR);
        }
        int rows = ordersMapper.compareAndSetStatus(orderId, OrderStateConstant.PREPARING,
                OrderStateConstant.DELIVERING, order.getVersion());
        if (rows == 0) {
            throw new BizException(ResultCode.ORDER_STATUS_ERROR);
        }
        // 预计送达/可取时间：自送=当前时间+店铺预计送达时长；自取=当前时间+出餐预估（复用预计时长，FR-07-03）
        int estimatedMin = shop.getEstimatedDeliveryMin() == null || shop.getEstimatedDeliveryMin() <= 0
                ? DEFAULT_ESTIMATED_MIN : shop.getEstimatedDeliveryMin();
        LocalDateTime estimatedTime = LocalDateTime.now().plusMinutes(estimatedMin);
        ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, orderId)
                .set(Orders::getEstimatedTime, estimatedTime));
        writeStatusLog(orderId, OrderStateConstant.PREPARING, OrderStateConstant.DELIVERING,
                OrderActionConstant.DELIVER, OrderOperatorConstant.MERCHANT, merchantUserId, null);
        return DeliverResultVO.of(OrderStateConstant.DELIVERING, estimatedTime.format(DT_FORMAT));
    }

    @Override
    @Transactional(readOnly = true)
    public StatisticsVO statistics(Long merchantUserId) {
        Shop shop = requireShop(merchantUserId);
        LocalDateTime dayStart = LocalDate.now().atStartOfDay();
        StatisticsVO vo = new StatisticsVO();
        vo.setTodayOrderCount(ordersMapper.selectCount(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getShopId, shop.getId())
                .ge(Orders::getCreateTime, dayStart)));
        Long todayAmount = ordersMapper.sumTodayAmount(shop.getId(), dayStart);
        Long todaySales = ordersMapper.sumTodaySales(shop.getId(), dayStart);
        vo.setTodayAmount(todayAmount == null ? 0L : todayAmount);
        vo.setTodaySales(todaySales == null ? 0L : todaySales);
        vo.setMonthSales(shop.getMonthSales() == null ? 0 : shop.getMonthSales());
        vo.setPendingAcceptCount(ordersMapper.selectCount(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getShopId, shop.getId())
                .eq(Orders::getStatus, OrderStateConstant.PENDING_ACCEPT)));
        return vo;
    }

    /** 商家端列表筛选：不传=全部；NEW 待接单；PROCESSING 进行中（制作中/配送中，接口文档 §4.11 FR-07-05） */
    private void applyMerchantStatusFilter(LambdaQueryWrapper<Orders> wrapper, String status) {
        if (!StringUtils.hasText(status)) {
            return;
        }
        if (OrderQueryConstant.NEW.equals(status)) {
            wrapper.eq(Orders::getStatus, OrderStateConstant.PENDING_ACCEPT);
        } else if (OrderQueryConstant.PROCESSING_MERCHANT.equals(status)) {
            wrapper.in(Orders::getStatus, OrderStateConstant.PREPARING, OrderStateConstant.DELIVERING);
        } else if (OrderStateConstant.COMPLETED.equals(status)) {
            wrapper.eq(Orders::getStatus, OrderStateConstant.COMPLETED);
        } else if (OrderStateConstant.CANCELLED.equals(status)) {
            wrapper.eq(Orders::getStatus, OrderStateConstant.CANCELLED);
        } else {
            throw new BizException(ResultCode.BAD_REQUEST, "status 仅支持 NEW/PROCESSING/COMPLETED/CANCELLED");
        }
    }

    private java.util.Map<Long, List<OrderItem>> batchLoadItems(List<Orders> orders) {
        List<Long> orderIds = orders.stream().map(Orders::getId).collect(Collectors.toList());
        if (orderIds.isEmpty()) {
            return java.util.Map.of();
        }
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                        .in(OrderItem::getOrderId, orderIds).orderByAsc(OrderItem::getId))
                .stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId));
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

    /** 订单须存在且属于本店，否则 1501/1505 */
    private Orders requireOrder(Long orderId, Long shopId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ResultCode.ORDER_NOT_FOUND);
        }
        if (!shopId.equals(order.getShopId())) {
            throw new BizException(ResultCode.ORDER_NO_PERMISSION);
        }
        return order;
    }

    private void writeStatusLog(Long orderId, String from, String to, String action, String operatorType,
                                Long operatorId, String remark) {
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(orderId);
        log.setFromStatus(from);
        log.setToStatus(to);
        log.setAction(action);
        log.setOperatorType(operatorType);
        log.setOperatorId(operatorId);
        log.setRemark(remark);
        orderStatusLogMapper.insert(log);
    }
}
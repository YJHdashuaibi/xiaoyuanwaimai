package com.example.xiaoyuanwaimai.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.xiaoyuanwaimai.cart.entity.CartItem;
import com.example.xiaoyuanwaimai.cart.mapper.CartItemMapper;
import com.example.xiaoyuanwaimai.common.constant.AuditConstant;
import com.example.xiaoyuanwaimai.common.constant.StatusConstant;
import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.coupon.entity.Coupon;
import com.example.xiaoyuanwaimai.coupon.mapper.CouponMapper;
import com.example.xiaoyuanwaimai.menu.entity.Dish;
import com.example.xiaoyuanwaimai.menu.mapper.DishMapper;
import com.example.xiaoyuanwaimai.order.assembler.OrderAssembler;
import com.example.xiaoyuanwaimai.order.constant.DeliveryTypeConstant;
import com.example.xiaoyuanwaimai.order.constant.OrderActionConstant;
import com.example.xiaoyuanwaimai.order.constant.OrderOperatorConstant;
import com.example.xiaoyuanwaimai.order.constant.OrderQueryConstant;
import com.example.xiaoyuanwaimai.order.constant.OrderStateConstant;
import com.example.xiaoyuanwaimai.order.dto.OrderItemForm;
import com.example.xiaoyuanwaimai.order.dto.SubmitOrderForm;
import com.example.xiaoyuanwaimai.order.entity.OrderItem;
import com.example.xiaoyuanwaimai.order.entity.OrderStatusLog;
import com.example.xiaoyuanwaimai.order.entity.Orders;
import com.example.xiaoyuanwaimai.order.mapper.OrderItemMapper;
import com.example.xiaoyuanwaimai.order.mapper.OrderStatusLogMapper;
import com.example.xiaoyuanwaimai.order.mapper.OrdersMapper;
import com.example.xiaoyuanwaimai.order.service.OrderService;
import com.example.xiaoyuanwaimai.order.vo.OrderDetailVO;
import com.example.xiaoyuanwaimai.order.vo.OrderListVO;
import com.example.xiaoyuanwaimai.order.vo.OrderStatusVO;
import com.example.xiaoyuanwaimai.order.vo.OrderSubmitResultVO;
import com.example.xiaoyuanwaimai.order.vo.OrderSubmitVO;
import com.example.xiaoyuanwaimai.shop.entity.Shop;
import com.example.xiaoyuanwaimai.shop.mapper.ShopMapper;
import com.example.xiaoyuanwaimai.user.entity.UserAddress;
import com.example.xiaoyuanwaimai.user.mapper.UserAddressMapper;
import com.example.xiaoyuanwaimai.user.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 订单服务实现（M06，接口清单 43；M07 扩展）
 * 下单校验顺序：幂等(D-09) → 店铺可下单(1202/1203/1205/1204) → 菜品在架可售(1302) → 起送价(1503) → 快照落库（FR-06-03、§5.3）
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 分页每页上限（接口设计文档 §1.4） */
    private static final int MAX_PAGE_SIZE = 100;

    /** 用户取消原因标记（接口设计文档 §4.10 cancel 规则，模拟支付场景无需真实退款） */
    private static final String CANCEL_REASON = "用户取消";

    private final OrdersMapper ordersMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderStatusLogMapper orderStatusLogMapper;
    private final CartItemMapper cartItemMapper;
    private final DishMapper dishMapper;
    private final ShopMapper shopMapper;
    private final UserAddressMapper userAddressMapper;
    private final CouponMapper couponMapper;
    private final MemberService memberService;
    private final OrderAssembler orderAssembler;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderSubmitResultVO submitOrder(Long userId, SubmitOrderForm form) {
        String deliveryType = form.getDeliveryType() == null || form.getDeliveryType().isBlank()
                ? DeliveryTypeConstant.SELF_DELIVERY : form.getDeliveryType();
        if (!DeliveryTypeConstant.SELF_DELIVERY.equals(deliveryType)
                && !DeliveryTypeConstant.SELF_PICKUP.equals(deliveryType)) {
            throw new BizException(ResultCode.BAD_REQUEST, "deliveryType 枚举非法");
        }
        if (form.getItems() == null || form.getItems().isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST, "items 不能为空");
        }
        // 0. 幂等前置检查：orderNo 已存在直接返回既有订单（接口文档 §4.10，1504 + data=原订单）
        Orders existed = ordersMapper.selectOne(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getOrderNo, form.getOrderNo()));
        if (existed != null) {
            if (!existed.getUserId().equals(userId)) {
                throw new BizException(ResultCode.ORDER_NO_PERMISSION);
            }
            return new OrderSubmitResultVO(toSubmitVO(existed), true);
        }
        // 1. 店铺可下单：审核通过 → 平台启用 → 营业中 → 时段内（接口文档 §4.10，错误码次序）
        Shop shop = shopMapper.selectById(form.getShopId());
        if (shop == null) {
            throw new BizException(ResultCode.SHOP_NOT_FOUND);
        }
        if (!AuditConstant.STATUS_APPROVED.equals(shop.getAuditStatus())) {
            throw new BizException(ResultCode.SHOP_NOT_APPROVED);
        }
        if (!StatusConstant.ENABLED.equals(shop.getStatus())) {
            throw new BizException(ResultCode.SHOP_DISABLED);
        }
        if (!StatusConstant.ENABLED.equals(shop.getBusinessStatus())) {
            throw new BizException(ResultCode.SHOP_CLOSED);
        }
        if (!withinOpenHours(shop)) {
            throw new BizException(ResultCode.SHOP_NOT_IN_OPEN_HOURS);
        }
        // 2. 菜品在架可售 + 归属本店（1302），同时核算金额（D-07：金额以分计）
        long dishAmount = 0L;
        for (OrderItemForm itemForm : form.getItems()) {
            Dish dish = dishMapper.selectById(itemForm.getDishId());
            if (dish == null || !StatusConstant.ENABLED.equals(dish.getStatus())
                    || !dish.getShopId().equals(shop.getId())) {
                throw new BizException(ResultCode.DISH_NOT_FOUND);
            }
            dishAmount += dish.getPrice() * itemForm.getQuantity();
        }
        // 3. 快照收货地址（D-07，取用户地址；地址须属于当前用户，防水平越权）
        UserAddress address = userAddressMapper.selectById(form.getAddressId());
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BizException(ResultCode.BAD_REQUEST, "收货地址无效");
        }
        // 4. 金额强一致：totalAmount = dish_amount + delivery_fee - coupon_discount（NFR-09）；自取配送费=0（FR-07-03）
        long deliveryFee = DeliveryTypeConstant.SELF_PICKUP.equals(deliveryType) ? 0L
                : (shop.getDeliveryFee() == null ? 0L : shop.getDeliveryFee());
        // 4.1 满减优惠券（B-05）：可选 couponId，校验券属于本店/生效/活动期内/订单达标，快照优惠信息
        long couponDiscount = 0L;
        Long couponId = null;
        String couponName = null;
        if (form.getCouponId() != null) {
            Coupon coupon = requireUsableCoupon(userId, form.getCouponId(), shop.getId(), dishAmount);
            couponId = coupon.getId();
            couponName = coupon.getName();
            couponDiscount = Math.min(coupon.getDiscount(), dishAmount + deliveryFee);
        }
        // 起送价以券前金额（菜品+配送费）为准（B-05：满减不影响起送门槛）
        long beforeCouponAmount = dishAmount + deliveryFee;
        if (beforeCouponAmount < shop.getMinPrice()) {
            throw new BizException(ResultCode.BELOW_MIN_PRICE);
        }
        long totalAmount = beforeCouponAmount - couponDiscount;
        if (totalAmount < 0L) {
            // 极端兜底：券额超过应付时不倒找，实付归零
            totalAmount = 0L;
        }
        // 5. 落单 + 快照明细 + 状态日志（本地事务，§5.3）
        Orders order = new Orders();
        order.setOrderNo(form.getOrderNo());
        order.setUserId(userId);
        order.setShopId(shop.getId());
        order.setReceiverName(address.getReceiverName());
        order.setReceiverPhone(address.getReceiverPhone());
        order.setReceiverAddress(address.getDetail());
        order.setRemark(form.getRemark());
        order.setDeliveryType(deliveryType);
        // 会员优先配送（B-10）：下单时按会员身份快照 priority=1，商家端优先展示与处理
        order.setPriority(memberService.isActive(userId) ? 1 : 0);
        order.setDishAmount(dishAmount);
        order.setDeliveryFee(deliveryFee);
        order.setCouponId(couponId);
        order.setCouponName(couponName);
        order.setCouponDiscount(couponDiscount);
        order.setTotalAmount(totalAmount);
        order.setStatus(OrderStateConstant.PENDING_PAYMENT);
        order.setVersion(0);
        try {
            ordersMapper.insert(order);
        } catch (DuplicateKeyException e) {
            // 高并发下唯一索引兜底幂等（D-09）：兜底按既有订单返回
            Orders raced = ordersMapper.selectOne(new LambdaQueryWrapper<Orders>()
                    .eq(Orders::getOrderNo, form.getOrderNo()));
            if (raced != null) {
                if (!raced.getUserId().equals(userId)) {
                    throw new BizException(ResultCode.ORDER_NO_PERMISSION);
                }
                return new OrderSubmitResultVO(toSubmitVO(raced), true);
            }
            throw e;
        }
        // create_time 为数据库默认值，回查一次以返回有效时间戳（D-01 时间契约 yyyy-MM-dd HH:mm:ss）
        Orders persisted = ordersMapper.selectById(order.getId());
        if (persisted != null) {
            order.setCreateTime(persisted.getCreateTime());
        }
        for (OrderItemForm itemForm : form.getItems()) {
            Dish dish = dishMapper.selectById(itemForm.getDishId());
            OrderItem detail = new OrderItem();
            detail.setOrderId(order.getId());
            detail.setDishId(dish.getId());
            detail.setDishName(dish.getName());
            detail.setDishImage(dish.getImage());
            detail.setDishPrice(dish.getPrice());
            detail.setQuantity(itemForm.getQuantity());
            detail.setSubtotal(dish.getPrice() * itemForm.getQuantity());
            orderItemMapper.insert(detail);
        }
        // 状态日志首条：NULL → PENDING_PAYMENT，action=CREATE，operator=USER（数据库设计文档 §5.12）
        writeStatusLog(order.getId(), null, OrderStateConstant.PENDING_PAYMENT,
                OrderActionConstant.CREATE, OrderOperatorConstant.USER, userId, null);
        // 6. 下单成功即从购物车删除对应条目（接口设计文档 §4.9 注，购物车仅承接下单入口）
        List<Long> dishIds = form.getItems().stream().map(OrderItemForm::getDishId).collect(Collectors.toList());
        cartItemMapper.delete(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .eq(CartItem::getShopId, shop.getId())
                .in(!dishIds.isEmpty(), CartItem::getDishId, dishIds));
        return new OrderSubmitResultVO(toSubmitVO(order), false);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<OrderListVO> pageMyOrders(Long userId, String status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<Orders>()
                .eq(Orders::getUserId, userId);
        applyStudentStatusFilter(wrapper, status);
        wrapper.orderByDesc(Orders::getCreateTime).orderByDesc(Orders::getId);
        Page<Orders> p = ordersMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        if (p.getRecords().isEmpty()) {
            return new PageResult<>(p.getTotal(), safePage, safeSize, List.of());
        }
        Map<Long, Shop> shopMap = batchLoadShops(p.getRecords());
        Map<Long, List<OrderItem>> itemMap = batchLoadItems(p.getRecords());
        List<OrderListVO> records = p.getRecords().stream()
                .map(o -> orderAssembler.toListVO(o, shopMap.get(o.getShopId()),
                        itemMap.getOrDefault(o.getId(), Collections.emptyList())))
                .collect(Collectors.toList());
        return new PageResult<>(p.getTotal(), safePage, safeSize, records);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderDetailVO getOrderDetail(Long userId, Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ResultCode.ORDER_NOT_FOUND);
        }
        if (!userId.equals(order.getUserId())) {
            throw new BizException(ResultCode.ORDER_NO_PERMISSION);
        }
        Shop shop = shopMapper.selectById(order.getShopId());
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId).orderByAsc(OrderItem::getId));
        List<OrderStatusLog> logs = orderStatusLogMapper.selectList(new LambdaQueryWrapper<OrderStatusLog>()
                .eq(OrderStatusLog::getOrderId, orderId).orderByAsc(OrderStatusLog::getId));
        return orderAssembler.toDetailVO(order, shop, items, logs);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderStatusVO cancelOrder(Long userId, Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ResultCode.ORDER_NOT_FOUND);
        }
        if (!userId.equals(order.getUserId())) {
            throw new BizException(ResultCode.ORDER_NO_PERMISSION);
        }
        if (!OrderStateConstant.PENDING_PAYMENT.equals(order.getStatus())
                && !OrderStateConstant.PENDING_ACCEPT.equals(order.getStatus())) {
            throw new BizException(ResultCode.ORDER_STATUS_ERROR);
        }
        // 乐观锁原子流转：仅当订单状态未被并发修改时生效（D-08，NFR-10）
        int rows = ordersMapper.compareAndSetStatus(orderId, order.getStatus(),
                OrderStateConstant.CANCELLED, order.getVersion());
        if (rows == 0) {
            throw new BizException(ResultCode.ORDER_STATUS_ERROR);
        }
        // 已支付待接单取消时标记取消原因（PENDING_ACCEPT 为已支付态；未支付取消也记录原因）
        ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, orderId)
                .set(Orders::getCancelReason, CANCEL_REASON));
        writeStatusLog(orderId, order.getStatus(), OrderStateConstant.CANCELLED,
                OrderActionConstant.CANCEL, OrderOperatorConstant.USER, userId, null);
        return OrderStatusVO.of(OrderStateConstant.CANCELLED);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderStatusVO completeOrder(Long userId, Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ResultCode.ORDER_NOT_FOUND);
        }
        if (!userId.equals(order.getUserId())) {
            throw new BizException(ResultCode.ORDER_NO_PERMISSION);
        }
        if (!OrderStateConstant.DELIVERING.equals(order.getStatus())) {
            throw new BizException(ResultCode.ORDER_STATUS_ERROR);
        }
        int rows = ordersMapper.compareAndSetStatus(orderId, OrderStateConstant.DELIVERING,
                OrderStateConstant.COMPLETED, order.getVersion());
        if (rows == 0) {
            throw new BizException(ResultCode.ORDER_STATUS_ERROR);
        }
        writeStatusLog(orderId, OrderStateConstant.DELIVERING, OrderStateConstant.COMPLETED,
                OrderActionConstant.COMPLETE, OrderOperatorConstant.USER, userId, null);
        return OrderStatusVO.of(OrderStateConstant.COMPLETED);
    }

    /** 学生端列表筛选：不传=全部；PROCESSING 进行中（待支付/待接单/制作中/配送中，接口文档 §4.10 FR-07-05） */
    private void applyStudentStatusFilter(LambdaQueryWrapper<Orders> wrapper, String status) {
        if (!StringUtils.hasText(status)) {
            return;
        }
        if (OrderQueryConstant.PROCESSING.equals(status)) {
            wrapper.in(Orders::getStatus, OrderStateConstant.PENDING_PAYMENT,
                    OrderStateConstant.PENDING_ACCEPT, OrderStateConstant.PREPARING,
                    OrderStateConstant.DELIVERING);
        } else if (OrderStateConstant.COMPLETED.equals(status)) {
            wrapper.eq(Orders::getStatus, OrderStateConstant.COMPLETED);
        } else if (OrderStateConstant.CANCELLED.equals(status)) {
            wrapper.eq(Orders::getStatus, OrderStateConstant.CANCELLED);
        } else {
            throw new BizException(ResultCode.BAD_REQUEST, "status 仅支持 PROCESSING/COMPLETED/CANCELLED");
        }
    }

    private Map<Long, Shop> batchLoadShops(List<Orders> orders) {
        List<Long> shopIds = orders.stream().map(Orders::getShopId).distinct()
                .collect(Collectors.toList());
        if (shopIds.isEmpty()) {
            return Map.of();
        }
        return shopMapper.selectBatchIds(shopIds).stream()
                .collect(Collectors.toMap(Shop::getId, s -> s));
    }

    private Map<Long, List<OrderItem>> batchLoadItems(List<Orders> orders) {
        List<Long> orderIds = orders.stream().map(Orders::getId).collect(Collectors.toList());
        if (orderIds.isEmpty()) {
            return Map.of();
        }
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                        .in(OrderItem::getOrderId, orderIds).orderByAsc(OrderItem::getId))
                .stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId));
    }

    /** 当前时间是否在营业时段内：openTime 为空=全天；跨午夜（close<open）按环形时段处理 */
    private boolean withinOpenHours(Shop shop) {
        if (shop.getOpenTime() == null) {
            return true;
        }
        LocalTime now = LocalTime.now();
        LocalTime open = shop.getOpenTime();
        LocalTime close = shop.getCloseTime() == null ? open : shop.getCloseTime();
        if (open.isAfter(close)) {
            return !now.isBefore(open) || !now.isAfter(close);
        }
        return !now.isBefore(open) && !now.isAfter(close);
    }

    /**
     * 校验优惠券可用性（B-05，B-10 会员专享券）：
     * 存在且未删除 → 属于本店 → 生效中 → 活动期内 → 订单菜金达到使用门槛 → 会员专享券须为有效会员
     * 券门槛按菜品金额 dishAmount 判定（不含配送费）
     */
    private Coupon requireUsableCoupon(Long userId, Long couponId, Long shopId, Long dishAmount) {
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null) {
            throw new BizException(ResultCode.COUPON_NOT_FOUND);
        }
        if (!coupon.getShopId().equals(shopId)) {
            throw new BizException(ResultCode.COUPON_NOT_USABLE, "该优惠券不属于当前商家");
        }
        if (!StatusConstant.ENABLED.equals(coupon.getStatus())) {
            throw new BizException(ResultCode.COUPON_NOT_USABLE, "该优惠券未生效");
        }
        LocalDateTime now = LocalDateTime.now();
        if (coupon.getStartTime() != null && now.isBefore(coupon.getStartTime())) {
            throw new BizException(ResultCode.COUPON_NOT_USABLE, "优惠券活动尚未开始");
        }
        if (coupon.getEndTime() != null && now.isAfter(coupon.getEndTime())) {
            throw new BizException(ResultCode.COUPON_NOT_USABLE, "优惠券活动已结束");
        }
        if (coupon.getThreshold() > 0 && dishAmount < coupon.getThreshold()) {
            throw new BizException(ResultCode.COUPON_NOT_USABLE, "订单未达到优惠券使用门槛");
        }
        if (Integer.valueOf(1).equals(coupon.getMemberOnly()) && !memberService.isActive(userId)) {
            throw new BizException(ResultCode.COUPON_NOT_USABLE, "该优惠券为会员专享券，开通会员后可使用");
        }
        return coupon;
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

    private OrderSubmitVO toSubmitVO(Orders order) {
        OrderSubmitVO vo = new OrderSubmitVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setDishAmount(order.getDishAmount());
        vo.setDeliveryFee(order.getDeliveryFee());
        vo.setCouponId(order.getCouponId());
        vo.setCouponName(order.getCouponName());
        vo.setCouponDiscount(order.getCouponDiscount());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setStatus(order.getStatus());
        vo.setCreateTime(order.getCreateTime() == null ? null
                : order.getCreateTime().format(DT_FORMAT));
        return vo;
    }
}
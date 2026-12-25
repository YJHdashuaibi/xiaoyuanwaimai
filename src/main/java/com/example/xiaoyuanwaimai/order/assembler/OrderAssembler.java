package com.example.xiaoyuanwaimai.order.assembler;

import com.example.xiaoyuanwaimai.common.utils.PhoneMaskUtil;
import com.example.xiaoyuanwaimai.shop.entity.Shop;
import com.example.xiaoyuanwaimai.order.entity.OrderItem;
import com.example.xiaoyuanwaimai.order.entity.OrderStatusLog;
import com.example.xiaoyuanwaimai.order.entity.Orders;
import com.example.xiaoyuanwaimai.order.vo.MerchantOrderVO;
import com.example.xiaoyuanwaimai.order.vo.OrderDetailVO;
import com.example.xiaoyuanwaimai.order.vo.OrderItemVO;
import com.example.xiaoyuanwaimai.order.vo.OrderListVO;
import com.example.xiaoyuanwaimai.order.vo.StatusLogVO;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 订单 VO 组装器（M07），学生端/商家端复用，保证展示口径一致：
 * - dishSummary 拼接规则：菜品名x数量、顿号分隔（接口设计文档 §4.10/§4.11）
 * - receiverPhone 一律脱敏（NFR-07）
 * - statusLogs 按时间升序全量留痕（FR-07-04，D-10）
 */
@Component
public class OrderAssembler {

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 学生端我的订单列表项（接口清单 45） */
    public OrderListVO toListVO(Orders order, Shop shop, List<OrderItem> items) {
        OrderListVO vo = new OrderListVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setShopId(order.getShopId());
        if (shop != null) {
            vo.setShopName(shop.getName());
            vo.setShopLogo(shop.getLogo());
        }
        vo.setTotalAmount(order.getTotalAmount());
        vo.setStatus(order.getStatus());
        vo.setCreateTime(order.getCreateTime() == null ? null : order.getCreateTime().format(DT_FORMAT));
        vo.setDishSummary(buildDishSummary(items));
        return vo;
    }

    /** 商家端本店订单列表项（接口清单 49，收货电话脱敏） */
    public MerchantOrderVO toMerchantListVO(Orders order, List<OrderItem> items) {
        MerchantOrderVO vo = new MerchantOrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setStatus(order.getStatus());
        vo.setCreateTime(order.getCreateTime() == null ? null : order.getCreateTime().format(DT_FORMAT));
        vo.setDishSummary(buildDishSummary(items));
        vo.setReceiverPhone(PhoneMaskUtil.mask(order.getReceiverPhone()));
        vo.setReceiverAddress(order.getReceiverAddress());
        vo.setRemark(order.getRemark());
        return vo;
    }

    /** 订单详情（接口清单 46/50，结构一致） */
    public OrderDetailVO toDetailVO(Orders order, Shop shop, List<OrderItem> items, List<OrderStatusLog> logs) {
        OrderDetailVO vo = new OrderDetailVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        if (shop != null) {
            vo.setShopName(shop.getName());
        }
        vo.setTotalAmount(order.getTotalAmount());
        vo.setDishAmount(order.getDishAmount());
        vo.setDeliveryFee(order.getDeliveryFee());
        vo.setCouponName(order.getCouponName());
        vo.setCouponDiscount(order.getCouponDiscount());
        vo.setStatus(order.getStatus());
        vo.setPriority(order.getPriority());
        vo.setDeliveryType(order.getDeliveryType());
        vo.setReceiverName(order.getReceiverName());
        vo.setReceiverPhone(PhoneMaskUtil.mask(order.getReceiverPhone()));
        vo.setReceiverAddress(order.getReceiverAddress());
        vo.setRemark(order.getRemark());
        vo.setEstimatedTime(order.getEstimatedTime() == null ? null : order.getEstimatedTime().format(DT_FORMAT));
        vo.setItems(toItemVOs(items));
        vo.setStatusLogs(toStatusLogVOs(logs));
        return vo;
    }

    private List<OrderItemVO> toItemVOs(List<OrderItem> items) {
        if (items == null) {
            return List.of();
        }
        return items.stream().map(i -> {
            OrderItemVO vo = new OrderItemVO();
            vo.setDishId(i.getDishId());
            vo.setDishName(i.getDishName());
            vo.setDishPrice(i.getDishPrice());
            vo.setQuantity(i.getQuantity());
            vo.setSubtotal(i.getSubtotal());
            return vo;
        }).collect(Collectors.toList());
    }

    private List<StatusLogVO> toStatusLogVOs(List<OrderStatusLog> logs) {
        if (logs == null) {
            return List.of();
        }
        return logs.stream().map(l -> {
            StatusLogVO vo = new StatusLogVO();
            vo.setToStatus(l.getToStatus());
            vo.setAction(l.getAction());
            vo.setOperatorType(l.getOperatorType());
            vo.setTime(l.getCreateTime() == null ? null : l.getCreateTime().format(DT_FORMAT));
            return vo;
        }).collect(Collectors.toList());
    }

    /** dishSummary 拼接：黄焖鸡米饭x2、卤蛋x1（接口设计文档 §4.10 示例） */
    private String buildDishSummary(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return null;
        }
        return items.stream()
                .map(i -> i.getDishName() + "x" + i.getQuantity())
                .collect(Collectors.joining("、"));
    }
}
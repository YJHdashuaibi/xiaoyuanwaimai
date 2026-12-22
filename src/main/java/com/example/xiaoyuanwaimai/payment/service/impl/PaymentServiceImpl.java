package com.example.xiaoyuanwaimai.payment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.order.constant.OrderActionConstant;
import com.example.xiaoyuanwaimai.order.constant.OrderOperatorConstant;
import com.example.xiaoyuanwaimai.order.constant.OrderStateConstant;
import com.example.xiaoyuanwaimai.order.entity.OrderStatusLog;
import com.example.xiaoyuanwaimai.order.entity.Orders;
import com.example.xiaoyuanwaimai.order.mapper.OrderStatusLogMapper;
import com.example.xiaoyuanwaimai.order.mapper.OrdersMapper;
import com.example.xiaoyuanwaimai.payment.constant.PaymentConstant;
import com.example.xiaoyuanwaimai.payment.entity.PaymentRecord;
import com.example.xiaoyuanwaimai.payment.mapper.PaymentRecordMapper;
import com.example.xiaoyuanwaimai.payment.service.PaymentService;
import com.example.xiaoyuanwaimai.payment.vo.PayResultVO;
import com.example.xiaoyuanwaimai.payment.vo.WalletVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 支付服务实现（M06，接口清单 44）
 * 模拟支付：校验订单本人（1505）→ 状态机前置（1506）→ 乐观锁流转 PENDING_PAYMENT → PENDING_ACCEPT，
 * 写支付流水（uk_payment_record_no 防重复回调，NFR-10）与状态日志（D-10，FR-07-04）
 */
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private static final DateTimeFormatter PAY_NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OrdersMapper ordersMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final OrderStatusLogMapper orderStatusLogMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PayResultVO pay(Long userId, String orderNo, String payPassword) {
        // 0. 支付密码校验（FR-06-05：模拟支付密码固定 123456），并用事务回滚保证流水一致性
        if (!PaymentConstant.MOCK_PAY_PASSWORD.equals(payPassword)) {
            throw new BizException(ResultCode.PAY_PASSWORD_ERROR);
        }
        // 1. 订单存在且属于当前用户（1501/1505，AC-10 防水平越权）
        Orders order = ordersMapper.selectOne(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getOrderNo, orderNo));
        if (order == null) {
            throw new BizException(ResultCode.ORDER_NOT_FOUND);
        }
        if (!order.getUserId().equals(userId)) {
            throw new BizException(ResultCode.ORDER_NO_PERMISSION);
        }
        // 2. 模拟钱包余额校验：演示环境恒定为充足余额，仅当余额低于应付金额时报 1509（正常不会触发）
        if (order.getTotalAmount() > PaymentConstant.MOCK_WALLET_BALANCE) {
            throw new BizException(ResultCode.PAY_BALANCE_NOT_ENOUGH);
        }
        // 3. 状态机前置：仅 PENDING_PAYMENT 可支付，否则 1506（已支付/已取消/流转中均拒绝）
        if (!OrderStateConstant.PENDING_PAYMENT.equals(order.getStatus())) {
            throw new BizException(ResultCode.PAY_ORDER_STATUS_ERROR);
        }
        // 4. 生成支付流水号：PAY + yyyyMMddHHmmss + 5位随机
        String paymentNo = "PAY" + LocalDateTime.now().format(PAY_NO_FORMAT)
                + String.format("%05d", ThreadLocalRandom.current().nextInt(100000));
        // 5. 乐观锁 + 状态机前置校验的原子流转（D-08，NFR-10）：PENDING_PAYMENT → PENDING_ACCEPT
        int rows = ordersMapper.compareAndSetStatus(order.getId(),
                OrderStateConstant.PENDING_PAYMENT, OrderStateConstant.PENDING_ACCEPT, order.getVersion());
        if (rows == 0) {
            throw new BizException(ResultCode.PAY_ORDER_STATUS_ERROR);
        }
        // 6. 写支付流水（幂等键 uk_payment_record_no，防重复回调）
        PaymentRecord record = new PaymentRecord();
        record.setPaymentNo(paymentNo);
        record.setOrderId(order.getId());
        record.setOrderNo(order.getOrderNo());
        record.setUserId(userId);
        record.setAmount(order.getTotalAmount());
        record.setChannel(PaymentConstant.CHANNEL_MOCK);
        record.setStatus(PaymentConstant.STATUS_SUCCESS);
        record.setPayTime(LocalDateTime.now());
        paymentRecordMapper.insert(record);
        // 7. 更新时间字段（用乐观锁之外的方式补齐支付时间，避免覆盖 version）
        ordersMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, order.getId())
                .set(Orders::getPayTime, LocalDateTime.now()));
        // 8. 状态日志全量留痕：PENDING_PAYMENT → PENDING_ACCEPT，action=PAY_SUCCESS（FR-07-04）
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(order.getId());
        log.setFromStatus(OrderStateConstant.PENDING_PAYMENT);
        log.setToStatus(OrderStateConstant.PENDING_ACCEPT);
        log.setAction(OrderActionConstant.PAY_SUCCESS);
        log.setOperatorType(OrderOperatorConstant.USER);
        log.setOperatorId(userId);
        orderStatusLogMapper.insert(log);
        // 9. 组装响应（接口清单 44）：paymentNo/orderNo/status/orderStatus
        PayResultVO vo = new PayResultVO();
        vo.setPaymentNo(paymentNo);
        vo.setOrderNo(order.getOrderNo());
        vo.setStatus(PaymentConstant.STATUS_SUCCESS);
        vo.setOrderStatus(OrderStateConstant.PENDING_ACCEPT);
        return vo;
    }

    @Override
    public WalletVO getMockWallet(Long userId) {
        // 模拟钱包：演示环境余额恒定充足，不做真实扣减（FR-06-05）
        WalletVO vo = new WalletVO();
        vo.setUserId(userId);
        vo.setBalance(PaymentConstant.MOCK_WALLET_BALANCE);
        vo.setChannel(PaymentConstant.CHANNEL_MOCK);
        return vo;
    }
}
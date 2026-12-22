package com.example.xiaoyuanwaimai.review.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.common.utils.NicknameMaskUtil;
import com.example.xiaoyuanwaimai.order.constant.OrderStateConstant;
import com.example.xiaoyuanwaimai.order.entity.Orders;
import com.example.xiaoyuanwaimai.order.mapper.OrdersMapper;
import com.example.xiaoyuanwaimai.review.dto.SubmitReviewForm;
import com.example.xiaoyuanwaimai.review.entity.Review;
import com.example.xiaoyuanwaimai.review.mapper.ReviewMapper;
import com.example.xiaoyuanwaimai.review.service.ReviewService;
import com.example.xiaoyuanwaimai.review.vo.ReviewSubmitVO;
import com.example.xiaoyuanwaimai.review.vo.ShopReviewListVO;
import com.example.xiaoyuanwaimai.shop.entity.Shop;
import com.example.xiaoyuanwaimai.shop.mapper.ShopMapper;
import com.example.xiaoyuanwaimai.user.entity.User;
import com.example.xiaoyuanwaimai.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 评价服务实现（M08，接口清单 54/55）
 * 提交评价顺序：订单存在(1501) → 本人(1505) → 已完成(1602) → 未评价(1601 + uk_review_order 唯一兜底)，
 * 成功后同步店铺 overall_rating 冗余聚合（FR-08-01）
 */
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 分页每页上限（接口设计文档 §1.4） */
    private static final int MAX_PAGE_SIZE = 100;

    private final OrdersMapper ordersMapper;
    private final ReviewMapper reviewMapper;
    private final ShopMapper shopMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewSubmitVO submitReview(Long userId, SubmitReviewForm form) {
        // 1. 订单存在（1501）且属于本人（1505，AC-10 防水平越权）
        Orders order = ordersMapper.selectById(form.getOrderId());
        if (order == null) {
            throw new BizException(ResultCode.ORDER_NOT_FOUND);
        }
        if (!order.getUserId().equals(userId)) {
            throw new BizException(ResultCode.ORDER_NO_PERMISSION);
        }
        // 2. 仅已完成订单可评价（1602，FR-08-01）
        if (!OrderStateConstant.COMPLETED.equals(order.getStatus())) {
            throw new BizException(ResultCode.REVIEW_NOT_COMPLETED);
        }
        // 3. 一单一评（1601，uk_review_order 唯一索引兜底）
        Long count = reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                .eq(Review::getOrderId, form.getOrderId()));
        if (count != null && count > 0) {
            throw new BizException(ResultCode.REVIEW_EXISTS);
        }
        // 4. 插入评价
        Review review = new Review();
        review.setOrderId(form.getOrderId());
        review.setUserId(userId);
        review.setShopId(order.getShopId());
        review.setRating(form.getRating());
        review.setContent(form.getContent());
        review.setCreateTime(LocalDateTime.now());
        try {
            reviewMapper.insert(review);
        } catch (DuplicateKeyException e) {
            // 并发重复评价：uk_review_order 兜底，仍按 1601 返回（接口设计文档 §4.12）
            throw new BizException(ResultCode.REVIEW_EXISTS);
        }
        // 5. 评价成功同步店铺 overall_rating 冗余聚合（数据库设计文档 §5.6）
        BigDecimal avgRating = reviewMapper.selectAvgRatingByShopId(order.getShopId());
        if (avgRating != null) {
            shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                    .eq(Shop::getId, order.getShopId())
                    .set(Shop::getOverallRating, avgRating));
        }
        // 6. 组装响应（接口清单 54）
        return ReviewSubmitVO.builder()
                .id(review.getId())
                .orderId(form.getOrderId())
                .rating(form.getRating())
                .content(form.getContent())
                .createTime(review.getCreateTime().format(DT_FORMAT))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<ShopReviewListVO> pageShopReview(Long shopId, int page, int size) {
        // export synchronize: review 公开范围 = 已完成订单的评价即对外展示（FR-08-01、FR-05-04）
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<Review>()
                .eq(Review::getShopId, shopId)
                .orderByDesc(Review::getCreateTime)
                .orderByDesc(Review::getId);
        Page<Review> p = reviewMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        if (p.getRecords().isEmpty()) {
            return new PageResult<>(p.getTotal(), safePage, safeSize, List.of());
        }
        // 批量加载评价人昵称（脱敏，NFR-07）
        List<Long> userIds = p.getRecords().stream()
                .map(Review::getUserId).distinct().collect(Collectors.toList());
        Map<Long, User> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity()));
        List<ShopReviewListVO> records = p.getRecords().stream().map(r -> {
            User user = userMap.get(r.getUserId());
            return ShopReviewListVO.builder()
                    .id(r.getId())
                    .userNickname(user == null ? null : NicknameMaskUtil.mask(user.getNickname()))
                    .rating(r.getRating())
                    .content(r.getContent())
                    .createTime(r.getCreateTime() == null ? null : r.getCreateTime().format(DT_FORMAT))
                    .build();
        }).collect(Collectors.toList());
        return new PageResult<>(p.getTotal(), safePage, safeSize, records);
    }
}